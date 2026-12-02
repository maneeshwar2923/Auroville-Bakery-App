-- ============================================================
-- Auroville Bakery DB Migration V4
-- Run once in Supabase SQL Editor
-- ============================================================
-- Changes:
--  1. Add role column to profiles
--  2. Add is_available to products
--  3. Add payment_ref to orders (UPI txn ID)
--  4. New table: production_plans
--  5. New table: pos_transactions
--  6. pg_cron: daily midnight stock reset from production_plans
--  7. pg_cron: 5 PM IST end-of-day discount trigger
--  8. Function: validate_and_place_order (atomic stock check + insert)
-- ============================================================

-- ── 1. profiles: add role ──────────────────────────────────
ALTER TABLE public.profiles
    ADD COLUMN IF NOT EXISTS role TEXT NOT NULL DEFAULT 'customer'
    CHECK (role IN ('customer', 'admin'));

-- Seed the first admin (replace with your actual user UUID after signup)
-- UPDATE public.profiles SET role = 'admin' WHERE email = 'admin@aurovillebakery.com';

-- ── 2. products: add is_available ──────────────────────────
ALTER TABLE public.products
    ADD COLUMN IF NOT EXISTS is_available BOOLEAN NOT NULL DEFAULT TRUE;

-- ── 3. orders: replace cash with UPI ref ──────────────────
-- Add payment_ref for UPI transaction ID entered by customer
ALTER TABLE public.orders
    ADD COLUMN IF NOT EXISTS payment_ref TEXT;

-- Change allowed payment_method values (safe migration)
-- Old column may have been TEXT; just update existing cash rows
UPDATE public.orders SET payment_method = 'upi' WHERE payment_method = 'cash';

-- ── 4. production_plans table ──────────────────────────────
CREATE TABLE IF NOT EXISTS public.production_plans (
    id            SERIAL PRIMARY KEY,
    product_id    INTEGER NOT NULL REFERENCES public.products(id) ON DELETE CASCADE,
    plan_date     DATE    NOT NULL DEFAULT CURRENT_DATE + 1,  -- tomorrow by default
    planned_qty   INTEGER NOT NULL CHECK (planned_qty >= 0),
    updated_by    UUID    REFERENCES public.profiles(id),
    created_at    TIMESTAMPTZ NOT NULL DEFAULT NOW(),
    UNIQUE (product_id, plan_date)  -- one plan per product per day
);

-- RLS: admins can do anything, customers read-only
ALTER TABLE public.production_plans ENABLE ROW LEVEL SECURITY;
CREATE POLICY "Admins manage plans"
    ON public.production_plans
    FOR ALL
    USING (
        EXISTS (SELECT 1 FROM public.profiles WHERE id = auth.uid() AND role = 'admin')
    );

-- ── 5. pos_transactions table ──────────────────────────────
CREATE TABLE IF NOT EXISTS public.pos_transactions (
    id             SERIAL PRIMARY KEY,
    items          JSONB  NOT NULL,           -- [{product_id, name, qty, price}]
    total_amount   NUMERIC(10, 2) NOT NULL,
    payment_method TEXT NOT NULL DEFAULT 'cash_counter',
    payment_ref    TEXT,                      -- UPI ref if paid by QR
    terminal_id    TEXT,                      -- e.g. 'bakery-counter-1'
    created_by     UUID REFERENCES public.profiles(id),
    created_at     TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

ALTER TABLE public.pos_transactions ENABLE ROW LEVEL SECURITY;
CREATE POLICY "Admins manage POS"
    ON public.pos_transactions
    FOR ALL
    USING (
        EXISTS (SELECT 1 FROM public.profiles WHERE id = auth.uid() AND role = 'admin')
    );

-- ── 6. pg_cron: midnight stock reset from production_plans ─
-- Requires pg_cron extension enabled in Supabase Dashboard → Extensions
SELECT cron.schedule(
    'apply-production-plans',       -- job name (must be unique)
    '1 18 * * *',                   -- 00:01 IST = 18:31 UTC previous day; use 18:31
    $$
    UPDATE public.products p
    SET
        current_stock  = pp.planned_qty,
        max_daily_stock = pp.planned_qty,
        stock_date     = pp.plan_date
    FROM public.production_plans pp
    WHERE pp.product_id = p.id
      AND pp.plan_date = CURRENT_DATE;
    $$
);

-- ── 7. pg_cron: 5 PM IST end-of-day discount trigger ──────
-- Calls the Edge Function notify-eod-discount via pg_net
-- pg_net extension must be enabled in Supabase Dashboard → Extensions
SELECT cron.schedule(
    'eod-discount-notify',
    '30 11 * * *',   -- 11:30 UTC = 5:00 PM IST
    $$
    SELECT net.http_post(
        url     := 'https://skthdbliavyjmwkoixhu.supabase.co/functions/v1/notify-eod-discount',
        headers := jsonb_build_object(
            'Content-Type',  'application/json',
            'Authorization', 'Bearer ' || current_setting('app.service_role_key', true)
        ),
        body    := '{}'::jsonb
    );
    $$
);

-- ── 8. Atomic order placement function ────────────────────
-- Called from Android via RPC; validates stock, inserts order + items, deducts stock
CREATE OR REPLACE FUNCTION public.place_order(
    p_user_id     UUID,
    p_items       JSONB,              -- [{product_id, quantity, price, product_name, image_name}]
    p_pickup_time TEXT,
    p_special_instructions TEXT DEFAULT '',
    p_payment_ref TEXT DEFAULT NULL
)
RETURNS JSONB
LANGUAGE plpgsql
SECURITY DEFINER
AS $$
DECLARE
    v_order_id    INTEGER;
    v_total       NUMERIC(10,2) := 0;
    v_item        JSONB;
    v_stock       INTEGER;
    v_product_id  INTEGER;
    v_qty         INTEGER;
    v_price       NUMERIC(10,2);
BEGIN
    -- Step 1: Validate stock for all items (atomic read-lock)
    FOR v_item IN SELECT * FROM jsonb_array_elements(p_items)
    LOOP
        v_product_id := (v_item->>'product_id')::INTEGER;
        v_qty        := (v_item->>'quantity')::INTEGER;

        SELECT current_stock INTO v_stock
        FROM public.products
        WHERE id = v_product_id AND is_available = TRUE
        FOR UPDATE;  -- row-level lock prevents race conditions

        IF v_stock IS NULL THEN
            RETURN jsonb_build_object('success', false, 'error', 'Product not found or unavailable: ' || v_product_id);
        END IF;

        IF v_stock < v_qty THEN
            RETURN jsonb_build_object(
                'success', false,
                'error', 'Insufficient stock for product ' || v_product_id,
                'available', v_stock,
                'requested', v_qty
            );
        END IF;

        v_total := v_total + (v_item->>'price')::NUMERIC * v_qty;
    END LOOP;

    -- Step 2: Insert order
    INSERT INTO public.orders (user_id, total_amount, status, payment_method, pickup_time, special_instructions, payment_ref)
    VALUES (p_user_id, v_total, 'placed', 'upi', p_pickup_time, p_special_instructions, p_payment_ref)
    RETURNING id INTO v_order_id;

    -- Step 3: Insert order_items + deduct stock
    FOR v_item IN SELECT * FROM jsonb_array_elements(p_items)
    LOOP
        v_product_id := (v_item->>'product_id')::INTEGER;
        v_qty        := (v_item->>'quantity')::INTEGER;
        v_price      := (v_item->>'price')::NUMERIC;

        INSERT INTO public.order_items (order_id, product_id, product_name, price, quantity, image_name)
        VALUES (
            v_order_id,
            v_product_id,
            v_item->>'product_name',
            v_price,
            v_qty,
            COALESCE(v_item->>'image_name', '')
        );

        UPDATE public.products
        SET current_stock = current_stock - v_qty
        WHERE id = v_product_id;
    END LOOP;

    -- Step 4: Award crumbs (1% of total, rounded down)
    UPDATE public.profiles
    SET crumbs = crumbs + floor(v_total * 0.01)::INTEGER
    WHERE id = p_user_id;

    -- Step 5: Clear user's cart
    DELETE FROM public.cart_items WHERE user_id = p_user_id;

    RETURN jsonb_build_object('success', true, 'order_id', v_order_id, 'total', v_total);
END;
$$;

-- Grant execute to authenticated users (customers placing orders)
GRANT EXECUTE ON FUNCTION public.place_order TO authenticated;

-- ── Done ───────────────────────────────────────────────────
-- Next steps:
--  1. Enable pg_cron in Supabase Dashboard → Extensions
--  2. Enable pg_net in Supabase Dashboard → Extensions
--  3. Set app.service_role_key in Supabase config (for pg_net auth)
--  4. Deploy Edge Function: notify-eod-discount (see docs/)
--  5. Update the admin user's role manually (see comment above)
