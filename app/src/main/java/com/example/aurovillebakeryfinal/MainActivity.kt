package com.example.aurovillebakeryfinal

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.view.Menu
import android.view.MenuItem
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.google.android.material.bottomnavigation.BottomNavigationView
import io.github.jan.supabase.auth.auth
import kotlinx.coroutines.launch


class MainActivity : AppCompatActivity() {

    private lateinit var bottomNav: BottomNavigationView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        Toast.makeText(this, getString(R.string.toast_welcome), Toast.LENGTH_SHORT).show()

        bottomNav = findViewById(R.id.bottomNavigation)

        if (savedInstanceState == null) {
            loadFragment(HomeFragment(), "HomeFragment")
            bottomNav.selectedItemId = R.id.navHome
        } else {
            lifecycleScope.launch {
                SessionHelper.restoreSession(this@MainActivity)
                if (CartManager.getCartItems().isEmpty()) {
                    CartManager.loadCart()
                }
            }
        }

        bottomNav.setOnItemSelectedListener { item ->
            when (item.itemId) {
                R.id.navHome -> {
                    loadFragment(HomeFragment(), "HomeFragment")
                    true
                }
                R.id.navCart -> {
                    loadFragment(CartFragment(), "CartFragment")
                    true
                }
                R.id.navOrders -> {
                    loadFragment(OrderHistoryFragment(), "OrderHistoryFragment")
                    true
                }
                R.id.navProfile -> {
                    loadFragment(ProfileFragment(), "ProfileFragment")
                    true
                }
                R.id.navAbout -> {
                    loadFragment(AboutFragment(), "AboutFragment")
                    true
                }
                else -> false
            }
        }
    }

    private fun loadFragment(fragment: androidx.fragment.app.Fragment, tag: String) {
        val currentFragment = supportFragmentManager.findFragmentByTag(tag)
        if (currentFragment != null && currentFragment.isVisible) {
            return
        }

        supportFragmentManager.popBackStack(null, androidx.fragment.app.FragmentManager.POP_BACK_STACK_INCLUSIVE)

        supportFragmentManager.beginTransaction()
            .setCustomAnimations(
                R.anim.fade_in,
                R.anim.fade_out
            )
            .replace(R.id.fragmentContainer, fragment, tag)
            .commit()
    }

    override fun onCreateOptionsMenu(menu: Menu?): Boolean {
        menuInflater.inflate(R.menu.options_menu, menu)
        return true
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        return when (item.itemId) {
            R.id.menu_home -> {
                loadFragment(HomeFragment(), "HomeFragment")
                bottomNav.selectedItemId = R.id.navHome
                true
            }
            R.id.menu_cart -> {
                loadFragment(CartFragment(), "CartFragment")
                bottomNav.selectedItemId = R.id.navCart
                true
            }
            R.id.menu_about -> {
                loadFragment(AboutFragment(), "AboutFragment")
                bottomNav.selectedItemId = R.id.navAbout
                true
            }
            R.id.menu_call -> {
                val dialIntent = Intent(Intent.ACTION_DIAL).apply {
                    data = Uri.parse("tel:${getString(R.string.bakery_phone)}")
                }
                startActivity(dialIntent)
                true
            }
            R.id.menu_logout -> {
                lifecycleScope.launch {
                    try {
                        SupabaseManager.client.auth.signOut()
                        SessionHelper.clearSession(this@MainActivity)
                        val intent = Intent(this@MainActivity, LoginActivity::class.java)
                        intent.putExtra("is_logged_out", true)
                        intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                        startActivity(intent)
                    } catch (e: Exception) {
                        Toast.makeText(this@MainActivity, "Error logging out", Toast.LENGTH_SHORT).show()
                    }
                }
                true
            }
            else -> super.onOptionsItemSelected(item)
        }
    }
}