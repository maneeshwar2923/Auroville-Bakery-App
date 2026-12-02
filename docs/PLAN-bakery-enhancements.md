# PLAN: Bakery Enhancements & UI Overhaul

## Overview
This plan outlines the architecture and execution steps for transforming the Auroville Bakery app into a production-grade e-commerce application.

## User Request Summary
- **Home Screen:** Add "50% Off" promotional banner, "Chef's Special" section, "Today's Special" section.
- **Filtering:** Add a new product filtering system.
- **Product Catalog:** Add many more products to the database.
- **Orders:** Introduce an `OrderDetailActivity` to view full order info (timestamp, status) and move the "Cancel" button inside.
- **Navigation:** Fix bottom navbar state so the currently active tab has a highlighted white icon, while others are dimmed.

---

## 📱 Mobile UX & Design Rules to Apply
1. **Thumb Zone Priority:** Filter chips and navigation must be easily reachable at the bottom or via smooth scrolling.
2. **Touch Targets:** All new filter chips and order detail buttons must be at least 48x48dp.
3. **Performance:** `RecyclerView` must be used for the new sections to prevent memory bloat (no nested ScrollViews without `nestedScrollingEnabled="false"`).

---

## Task Breakdown / Implementation Phases

### Phase 1: Database & Backend (`backend-specialist`)
1. **Schema Update (if dynamic approach chosen):** Add columns like `is_special`, `discount_tag` to the `products` table.
2. **Orders Schema:** Ensure `orders` table tracks exact timestamps and an `order_status` column (e.g., Pending, Cancelled).
3. **Data Generation:** Write a Node.js seed script to insert 15-20 new bakery products (Cakes, Cookies, Savory, Breads).

### Phase 2: Core UI Fixes (`mobile-developer`)
1. **Bottom Navigation State:** 
   - Update `MainActivity.kt` to dynamically set `app:tint="@color/white"` to the active tab's `ImageView` and `#999999` to the inactive ones.
   - Ensure the views are updated on click.

### Phase 3: Home Screen Overhaul (`frontend-specialist`)
1. **Promotional Banner:** Add a visually striking 50% off CardView banner at the top of the Home layout.
2. **Filter System:** Add a horizontally scrolling `ChipGroup` (All, Breads, Pastries, Cakes, Savory) just above the "All Products" list.
3. **Specials Sections:** 
   - Rename / repurpose the existing horizontal Featured list to "Chef's Special".
   - Add another horizontal `RecyclerView` for "Today's Special".
4. **Logic Integration:** Hook up the Filter chips in `HomeFragment.kt` to filter the `allProducts` list in memory.

### Phase 4: Order Details Feature (`mobile-developer`)
1. **Layout Creation:** Create `activity_order_detail.xml` (Full page view for an order).
2. **Activity Logic:** Create `OrderDetailActivity.kt`. Pass the Order ID from the `OrderHistoryFragment` via Intent.
3. **UI Refactor:** Remove the "Cancel" button from `item_order.xml`. Add a "View Details" click listener covering the whole card.
4. **Action:** Implement "Cancel Order" logic inside the new details screen.

---

## Orchestration Details
**Agents Assigned:** `project-planner`, `mobile-developer`, `frontend-specialist`, `backend-specialist`
**Gate Status:** Waiting for user confirmation on Data Architecture (Static vs Dynamic) and Order Deletion behavior.
