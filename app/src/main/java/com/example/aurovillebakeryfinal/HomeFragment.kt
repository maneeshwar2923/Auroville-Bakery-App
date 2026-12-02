package com.example.aurovillebakeryfinal

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.util.Log
import android.view.ContextMenu
import android.view.LayoutInflater
import android.view.MenuItem
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.google.android.material.chip.ChipGroup
import io.github.jan.supabase.postgrest.postgrest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

/**
 * HomeFragment — fetches products from Supabase and displays in RecyclerView.
 * Supports search filtering by category.
 */
class HomeFragment : Fragment() {


    private val TAG = "HomeFragment"

    private var selectedProduct: Product? = null
    private var allProducts: ArrayList<Product> = ArrayList()

    override fun onAttach(context: Context) {
        super.onAttach(context)
        Log.d(TAG, "onAttach: HomeFragment attached to activity")
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        Log.d(TAG, "onCreateView: Creating HomeFragment view")
        return inflater.inflate(R.layout.fragment_home, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        
        setupPromoBanners(view)
        setupFeaturedProducts(view)
        setupFilterChips(view)
        loadProducts(view)
        
        // Sync cart and update sticky banner
        viewLifecycleOwner.lifecycleScope.launch {
            CartManager.loadCart()
            updateStickyCart(view)
            val rv = view.findViewById<RecyclerView>(R.id.rvProducts)
            val adapter = rv.adapter as? ProductAdapter
            adapter?.syncWithCart()
        }
        
        // Custom Cakes Banner Click Listener
        val btnHomeCustomCake = view.findViewById<View>(R.id.btnHomeCustomCake)
        btnHomeCustomCake?.setOnClickListener {
            parentFragmentManager.beginTransaction()
                .replace(R.id.fragmentContainer, CustomCakeFragment(), "CustomCakeFragment")
                .addToBackStack("CustomCakeFragment")
                .commit()
        }
        
        // Click sticky cart to go to Cart tab
        val layoutStickyCart = view.findViewById<View>(R.id.layoutStickyCart)
        layoutStickyCart?.setOnClickListener {
            try {
                val bottomNav = requireActivity().findViewById<com.google.android.material.bottomnavigation.BottomNavigationView>(R.id.bottomNavigation)
                bottomNav?.selectedItemId = R.id.navCart
            } catch (e: Exception) {
                Log.e(TAG, "NavCart error: ${e.message}")
            }
        }

        // ═══ Search Focus Mode ═══
        val etSearch = view.findViewById<android.widget.EditText>(R.id.etSearchProducts)
        val overlay = view.findViewById<View>(R.id.viewSearchOverlay)
        val rvSearch = view.findViewById<RecyclerView>(R.id.rvSearchResults)

        // Compact search results adapter
        val searchAdapter = SearchResultAdapter(
            results = ArrayList(),
            onAdd = { product ->
                viewLifecycleOwner.lifecycleScope.launch {
                    CartManager.addToCart(product, 1)
                    updateStickyCart(view)
                    Toast.makeText(requireContext(), "${product.name} added to cart!", Toast.LENGTH_SHORT).show()
                }
                exitSearchMode(etSearch, overlay, rvSearch)
            },
            onTap = { product ->
                exitSearchMode(etSearch, overlay, rvSearch)
                val bottomSheet = ProductDetailBottomSheet()
                bottomSheet.product = product
                bottomSheet.onAddToCart = { p, q ->
                    viewLifecycleOwner.lifecycleScope.launch {
                        CartManager.addToCart(p, q)
                        updateStickyCart(view)
                    }
                }
                bottomSheet.show(parentFragmentManager, "ProductDetailBottomSheet")
            }
        )
        rvSearch?.layoutManager = LinearLayoutManager(requireContext())
        rvSearch?.adapter = searchAdapter

        // Enter search mode on focus
        etSearch?.setOnFocusChangeListener { _, hasFocus ->
            if (hasFocus) {
                overlay?.alpha = 0f
                overlay?.visibility = View.VISIBLE
                rvSearch?.visibility = View.VISIBLE
                searchAdapter.updateResults(allProducts)
                overlay?.animate()?.alpha(1f)?.setDuration(200)?.start()
            }
        }

        // Tap overlay to exit search mode
        overlay?.setOnClickListener {
            exitSearchMode(etSearch, overlay, rvSearch)
        }

        // Real-time filter as user types
        etSearch?.addTextChangedListener(object : android.text.TextWatcher {
            override fun beforeTextChanged(s: CharSequence?, start: Int, count: Int, after: Int) {}
            override fun onTextChanged(s: CharSequence?, start: Int, before: Int, count: Int) {}
            override fun afterTextChanged(s: android.text.Editable?) {
                val query = s.toString().trim().lowercase()
                if (query.isEmpty()) {
                    searchAdapter.updateResults(allProducts)
                } else {
                    val filtered = allProducts.filter { it.name.lowercase().contains(query) }
                    searchAdapter.updateResults(ArrayList(filtered))
                }
            }
        })
    }

    private fun setupPromoBanners(view: View) {
        val viewPager = view.findViewById<androidx.viewpager2.widget.ViewPager2>(R.id.viewPagerPromo)
        val banners = listOf(
            PromoBanner("50% OFF", "Use code BAKE50 for 50% off your first order!", "#121212", "#FFFFFF", "#BBDEFB", "#FFFFFF", R.drawable.lemon_pound_cake),
            PromoBanner("Summer Fest", "Fresh Blueberry & Cherry Pies now baking!", "#2E151B", "#FFCDD2", "#EF9A9A", "#FFCDD2", R.drawable.blueberry_pie),
            PromoBanner("Go Organic", "Use code ORGANIC20 for 20% off on your bill!", "#1B2A1E", "#C8E6C9", "#A5D6A7", "#C8E6C9", R.drawable.sourdough),
            PromoBanner("Loyalty Rewards", "Earn 10 Crumbs for every ₹100 spent!", "#2B2118", "#FFE0B2", "#FFCC80", "#FFE0B2", R.drawable.cinnamon_roll)
        )
        viewPager?.adapter = PromoBannerAdapter(banners)
        
        // Auto scroll
        viewLifecycleOwner.lifecycleScope.launch {
            while (true) {
                kotlinx.coroutines.delay(4000)
                viewPager?.let {
                    if (it.adapter?.itemCount ?: 0 > 0) {
                        it.currentItem = (it.currentItem + 1) % (it.adapter?.itemCount ?: 1)
                    }
                }
            }
        }
    }

    private fun updateStickyCart(view: View) {
        val count = CartManager.getCartCount()
        val total = CartManager.getCartTotal()
        val stickyCart = view.findViewById<View>(R.id.layoutStickyCart)
        val tvItems = view.findViewById<android.widget.TextView>(R.id.tvStickyCartItems)
        
        if (count > 0) {
            stickyCart?.visibility = View.VISIBLE
            tvItems?.text = "$count Items | ₹$total"
        } else {
            stickyCart?.visibility = View.GONE
        }
    }

    private fun setupFeaturedProducts(view: View) {
        val cvCroissant = view.findViewById<View>(R.id.cvFeaturedCroissant)
        val cvCake = view.findViewById<View>(R.id.cvFeaturedCake)
        val cvSourdough = view.findViewById<View>(R.id.cvFeaturedSourdough)
        val cvPie = view.findViewById<View>(R.id.cvFeaturedPie)
        val cvTodaysSpecial = view.findViewById<View>(R.id.cvTodaysSpecial)
        
        val launchDetail: (String) -> Unit = { query ->
            // Match to fully loaded live inventory object
            val product = allProducts.find { it.name.contains(query, ignoreCase = true) }
            
            if (product != null) {
                val bottomSheet = ProductDetailBottomSheet()
                bottomSheet.product = product
                bottomSheet.onAddToCart = { selectedProduct, quantity ->
                    viewLifecycleOwner.lifecycleScope.launch {
                        CartManager.addToCart(selectedProduct, quantity)
                        updateStickyCart(view)
                        val adapterList = view.findViewById<RecyclerView>(R.id.rvProducts).adapter as? ProductAdapter
                        adapterList?.syncWithCart()
                    }
                }
                bottomSheet.show(parentFragmentManager, "ProductDetailBottomSheet")
            } else {
                Toast.makeText(requireContext(), "Warming up ovens, please wait...", Toast.LENGTH_SHORT).show()
            }
        }

        cvCroissant?.setOnClickListener { launchDetail("Croissant") }
        cvSourdough?.setOnClickListener { launchDetail("Sourdough") }
        cvCake?.setOnClickListener { launchDetail("Chocolate Cake") }
        cvPie?.setOnClickListener { launchDetail("Apple Pie") }
        cvTodaysSpecial?.setOnClickListener { launchDetail("Biscuits") }
    }

    private fun setupFilterChips(view: View) {
        val chipGroup = view.findViewById<ChipGroup>(R.id.chipGroupFilter)
        chipGroup?.setOnCheckedStateChangeListener { _, checkedIds ->
            if (checkedIds.isEmpty()) return@setOnCheckedStateChangeListener
            
            val filteredList = when (checkedIds[0]) {
                R.id.chipAll -> allProducts
                R.id.chipBreads -> allProducts.filter { it.category == "Breads" }
                R.id.chipPastries -> allProducts.filter { it.category == "Pastries" }
                R.id.chipCakes -> allProducts.filter { it.category == "Cakes" }
                R.id.chipCookies -> allProducts.filter { it.category == "Cookies" }
                R.id.chipPies -> allProducts.filter { it.category == "Pies" }
                R.id.chipPizza -> allProducts.filter { it.category == "Pizza" }
                else -> allProducts
            }
            
            val recyclerView = view.findViewById<RecyclerView>(R.id.rvProducts)
            val adapter = recyclerView.adapter as? ProductAdapter
            adapter?.updateData(filteredList) ?: setupRecyclerView(view, filteredList)
        }
    }

    private fun loadProducts(view: View) {
        viewLifecycleOwner.lifecycleScope.launch {
            try {
                // Fetch only available products; stock rotation is handled server-side by pg_cron
                val products = withContext(Dispatchers.IO) {
                    SupabaseManager.client.postgrest["products"]
                        .select()
                        .decodeList<Product>()
                        .filter { it.isAvailable }
                }

                allProducts.clear()
                allProducts.addAll(products)
                setupRecyclerView(view, allProducts)

                // Keep cart in sync after products load
                CartManager.loadCart()
                val adapter = view.findViewById<RecyclerView>(R.id.rvProducts).adapter as? ProductAdapter
                adapter?.syncWithCart()
                updateStickyCart(view)
            } catch (e: Exception) {
                Log.e(TAG, "Error loading products: ${e.message}")
                context?.let { ctx ->
                    Toast.makeText(ctx, "Error loading products", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }


    private fun setupRecyclerView(view: View, products: List<Product>) {
        val recyclerView = view.findViewById<RecyclerView>(R.id.rvProducts)
        val productList = ArrayList(products)

        val adapter = ProductAdapter(
            products = productList,

            onAddToCart = { product, quantity ->
                viewLifecycleOwner.lifecycleScope.launch {
                    CartManager.addToCart(product, quantity)
                    updateStickyCart(view)
                    Toast.makeText(
                        requireContext(),
                        "${product.name} added! Cart: ${CartManager.getCartCount()} items",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            },

            onItemClick = { product ->
                val bottomSheet = ProductDetailBottomSheet()
                bottomSheet.product = product
                bottomSheet.onAddToCart = { selectedProduct, quantity ->
                    viewLifecycleOwner.lifecycleScope.launch {
                        CartManager.addToCart(selectedProduct, quantity)
                        updateStickyCart(view)
                        val adapterList = view.findViewById<RecyclerView>(R.id.rvProducts).adapter as? ProductAdapter
                        adapterList?.syncWithCart()
                    }
                }
                bottomSheet.show(parentFragmentManager, "ProductDetailBottomSheet")
            },

            onItemLongClick = { product, itemView ->
                selectedProduct = product
                registerForContextMenu(itemView)
                requireActivity().openContextMenu(itemView)
            }
        )

        recyclerView.layoutManager = LinearLayoutManager(requireContext())
        recyclerView.adapter = adapter
    }

    override fun onCreateContextMenu(
        menu: ContextMenu,
        v: View,
        menuInfo: ContextMenu.ContextMenuInfo?
    ) {
        super.onCreateContextMenu(menu, v, menuInfo)
        requireActivity().menuInflater.inflate(R.menu.context_menu, menu)
        menu.setHeaderTitle(selectedProduct?.name ?: "Product")
    }

    override fun onContextItemSelected(item: MenuItem): Boolean {
        val product = selectedProduct ?: return super.onContextItemSelected(item)

        return when (item.itemId) {
            R.id.ctx_view_details -> {
                val intent = Intent(requireContext(), ProductDetailActivity::class.java).apply {
                    putExtra("product_id", product.id)
                    putExtra("product_name", product.name)
                    putExtra("product_price", product.price)
                    putExtra("product_image_name", product.imageName)
                    putExtra("product_description", product.description)
                    putExtra("product_category", product.category)
                }
                startActivity(intent)
                true
            }
            R.id.ctx_add_to_cart -> {
                viewLifecycleOwner.lifecycleScope.launch {
                    val message = CartManager.addToCart(product)
                    Toast.makeText(requireContext(), message, Toast.LENGTH_SHORT).show()
                }
                true
            }
            else -> super.onContextItemSelected(item)
        }
    }

    private fun exitSearchMode(
        etSearch: android.widget.EditText?,
        overlay: View?,
        rvSearch: RecyclerView?
    ) {
        etSearch?.clearFocus()
        etSearch?.setText("")
        // Hide keyboard
        val imm = requireContext().getSystemService(Context.INPUT_METHOD_SERVICE) as android.view.inputmethod.InputMethodManager
        imm.hideSoftInputFromWindow(etSearch?.windowToken, 0)
        // Fade out overlay
        overlay?.animate()?.alpha(0f)?.setDuration(200)?.withEndAction {
            overlay.visibility = View.GONE
        }?.start()
        rvSearch?.visibility = View.GONE
    }

    override fun onDetach() {
        super.onDetach()
        Log.d(TAG, "onDetach: HomeFragment detached from activity")
    }
}
