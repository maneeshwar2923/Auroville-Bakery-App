-- ==========================================
-- Auroville Bakery DB Migration V3
-- ==========================================
-- Changes: Transitioning to Pre-Booking Engine
-- 1. Adds `current_stock` (Integer) to products
-- 2. Adds `max_daily_stock` (Integer) to products
-- 3. Adds `stock_date` (Date) to tracking when last reset

-- Add Inventory Columns to 'products' Table
ALTER TABLE public.products ADD COLUMN IF NOT EXISTS current_stock integer DEFAULT 100;
ALTER TABLE public.products ADD COLUMN IF NOT EXISTS max_daily_stock integer DEFAULT 100;
ALTER TABLE public.products ADD COLUMN IF NOT EXISTS stock_date date DEFAULT CURRENT_DATE;

-- (Optional) Default Seed Data to simulate the requested random ranges
-- Croissants (approx 150-380)
UPDATE public.products SET max_daily_stock = 250, current_stock = 250 WHERE name ILIKE '%croissant%';
-- Breads (approx 200-350)
UPDATE public.products SET max_daily_stock = 300, current_stock = 300 WHERE name ILIKE '%bread%';
-- Muffins (approx 100-150)
UPDATE public.products SET max_daily_stock = 120, current_stock = 120 WHERE name ILIKE '%muffin%';
