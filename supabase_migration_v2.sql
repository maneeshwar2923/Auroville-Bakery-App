-- Bakery V2 Migration Script

-- 1. Add 'crumbs' column to profiles (Fixes the missing points issue)
ALTER TABLE public.profiles ADD COLUMN IF NOT EXISTS crumbs integer DEFAULT 0;

-- 2. Add payment fields to existing orders table
ALTER TABLE public.orders ADD COLUMN IF NOT EXISTS payment_method text DEFAULT 'cash';
ALTER TABLE public.orders ADD COLUMN IF NOT EXISTS payment_status text DEFAULT 'pending';
ALTER TABLE public.orders ADD COLUMN IF NOT EXISTS pickup_time text DEFAULT '';
ALTER TABLE public.orders ADD COLUMN IF NOT EXISTS special_instructions text DEFAULT '';

-- 3. Update existing orders to have a default payment method
UPDATE public.orders SET payment_method = 'cash', payment_status = 'pending' WHERE payment_method IS NULL;

-- 4. Enable RLS if needed for any new tables (None created yet, reusing orders table is cleaner)
