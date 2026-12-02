-- v4_atomic_orders_and_rls.sql
-- This script implements Phase 2: Atomic Ordering and Security Policies.

-- 1. Create the atomic order placement function
CREATE OR REPLACE FUNCTION place_order_atomic(
    p_user_id UUID,
    p_order_data JSONB,
    p_order_items JSONB
) RETURNS JSONB AS $$
DECLARE
    v_order_id BIGINT;
    v_item JSONB;
    v_product_id BIGINT;
    v_quantity INT;
    v_total_amount DECIMAL;
    v_crumbs_earned INT;
    v_current_stock INT;
BEGIN
    -- Extract total amount from order data
    v_total_amount := (p_order_data->>'total_amount')::DECIMAL;
    
    -- Calculate crumbs (1 crumb per ₹10 spent, rounded down)
    v_crumbs_earned := FLOOR(v_total_amount / 10);

    -- Check stock availability for all items first
    FOR v_item IN SELECT * FROM jsonb_array_elements(p_order_items)
    LOOP
        v_product_id := (v_item->>'product_id')::BIGINT;
        v_quantity := (v_item->>'quantity')::INT;
        
        SELECT current_stock INTO v_current_stock FROM products WHERE id = v_product_id FOR UPDATE;
        
        IF v_current_stock < v_quantity THEN
            RAISE EXCEPTION 'Insufficient stock for product id %', v_product_id;
        END IF;
    END LOOP;

    -- Insert Order
    INSERT INTO orders (
        user_id, 
        total_amount, 
        status, 
        pickup_time, 
        payment_status, 
        payment_method, 
        payment_ref,
        address
    ) VALUES (
        p_user_id,
        v_total_amount,
        p_order_data->>'status',
        p_order_data->>'pickup_time',
        p_order_data->>'payment_status',
        p_order_data->>'payment_method',
        p_order_data->>'payment_ref',
        p_order_data->>'address'
    ) RETURNING id INTO v_order_id;

    -- Insert Order Items and Update Stock
    FOR v_item IN SELECT * FROM jsonb_array_elements(p_order_items)
    LOOP
        v_product_id := (v_item->>'product_id')::BIGINT;
        v_quantity := (v_item->>'quantity')::INT;

        INSERT INTO order_items (order_id, product_id, quantity, price)
        VALUES (v_order_id, v_product_id, v_quantity, (v_item->>'price')::DECIMAL);

        UPDATE products 
        SET current_stock = current_stock - v_quantity 
        WHERE id = v_product_id;
    END LOOP;

    -- Update User Crumbs
    UPDATE profiles 
    SET crumbs = crumbs + v_crumbs_earned
    WHERE id = p_user_id;

    -- Clear Cart
    DELETE FROM cart WHERE user_id = p_user_id;

    RETURN jsonb_build_object(
        'success', true,
        'order_id', v_order_id,
        'crumbs_earned', v_crumbs_earned
    );
EXCEPTION WHEN OTHERS THEN
    RETURN jsonb_build_object(
        'success', false,
        'error', SQLERRM
    );
END;
$$ LANGUAGE plpgsql SECURITY DEFINER;

-- 2. Row Level Security (RLS) Policies

-- Disable RLS if not enabled (safety)
ALTER TABLE products ENABLE ROW LEVEL SECURITY;
ALTER TABLE orders ENABLE ROW LEVEL SECURITY;
ALTER TABLE order_items ENABLE ROW LEVEL SECURITY;
ALTER TABLE profiles ENABLE ROW LEVEL SECURITY;
ALTER TABLE cart ENABLE ROW LEVEL SECURITY;

-- Products: Everyone can view, only admin (if implemented) can modify
DROP POLICY IF EXISTS "Public read access for products" ON products;
CREATE POLICY "Public read access for products" ON products FOR SELECT USING (true);

-- Orders: Users can only see their own orders
DROP POLICY IF EXISTS "Users can view own orders" ON orders;
CREATE POLICY "Users can view own orders" ON orders FOR SELECT USING (auth.uid() = user_id);
DROP POLICY IF EXISTS "Users can insert own orders" ON orders;
CREATE POLICY "Users can insert own orders" ON orders FOR INSERT WITH CHECK (auth.uid() = user_id);

-- Order Items: Users can only see items of their own orders
DROP POLICY IF EXISTS "Users can view own order items" ON order_items;
CREATE POLICY "Users can view own order items" ON order_items FOR SELECT 
USING (EXISTS (SELECT 1 FROM orders WHERE orders.id = order_items.order_id AND orders.user_id = auth.uid()));

-- Profiles: Users can only see/edit their own profile
DROP POLICY IF EXISTS "Users can view own profile" ON profiles;
CREATE POLICY "Users can view own profile" ON profiles FOR SELECT USING (auth.uid() = id);
DROP POLICY IF EXISTS "Users can update own profile" ON profiles;
CREATE POLICY "Users can update own profile" ON profiles FOR UPDATE USING (auth.uid() = id);

-- Cart: Users can only see/edit their own cart
DROP POLICY IF EXISTS "Users can manage own cart" ON cart;
CREATE POLICY "Users can manage own cart" ON cart ALL USING (auth.uid() = user_id);

-- 3. Scheduled Stock Reset (Optional/Premium)
-- Note: This requires the 'pg_cron' extension to be enabled in Supabase (Database -> Extensions).
-- If you want to enable it, first run: CREATE EXTENSION IF NOT EXISTS pg_cron;
-- Then you can schedule the stock reset:
-- SELECT cron.schedule('0 0 * * *', $$ UPDATE products SET current_stock = 50 $$);
