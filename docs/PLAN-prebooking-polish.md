# PLAN: Pre-Booking Polish & Scarcity Refresh Engine

## 🔴 Phase 0: Socratic Gate & Brainstorming
- Check the Orchestration Report for brainstormed options regarding the server-side vs client-side daily stock regeneration strategy.

## 🛠️ Phase 1: Refining the Quantity Stepper
- **File**: `bottom_sheet_product_detail.xml`
- **Action**: Replace the generic `ic_media_previous` and `ic_media_next` icons with modern, custom `+` and `-` typography or clean vector icons that fit the aesthetics.

## 📅 Phase 2: Custom Cake UX Flow
- **Back Navigation**: Inject a `MaterialToolbar` with a distinct `ic_back` or close button in `fragment_custom_cake.xml`. Wire this in `CustomCakeFragment.kt` to pop the backstack so users aren't trapped.
- **DatePicker Fixing**: The built-in picker uses the system default theme which can cause white-on-white text issues in dark mode setups. 
  - **Action**: Create or assign a specialized high-contrast theme via `R.style.CustomDatePickerTheme` in `styles.xml` to force visible text.

## 🎯 Phase 3: Chef's Special Live Integration
- **Context**: The horizontal scrolling top cards (`cvFeaturedCroissant`, `cvFeaturedCake`, etc.) in `fragment_home.xml` are hardcoded presentation elements right now.
- **Action**: Write click listeners in `HomeFragment.kt`. On click, scan the `allProducts` backend list for the corresponding item (e.g. `product.name == "Butter Croissant"`), and pass that `Product` to the `ProductDetailBottomSheet` to ensure its stock is correctly tracked.

## 🔄 Phase 4: Daily Inventory Refresh
- **Implementation**: Based on brainstorm approval.
  - Likely tracking the `stock_date` parameter inside `Product.kt`.
  - Creating logic to apply randomized limits (Croissants: 150-380, Breads: 200-350, etc.) universally safely.

## 🚦 Verification Checklist
- [ ] Stepper buttons no longer look like VCR controls.
- [ ] Custom Cake request page has a functional Back button.
- [ ] DatePicker text is easily legible.
- [ ] Clicking any Chef's Special card invokes the accurate Bottom Sheet detailing its live stock.
- [ ] Stock correctly refreshes at midnight every day.
