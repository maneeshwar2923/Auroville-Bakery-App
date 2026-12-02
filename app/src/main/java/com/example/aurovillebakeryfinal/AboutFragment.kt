package com.example.aurovillebakeryfinal

import android.content.Context
import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.fragment.app.Fragment

/**
 * UNIT 4: AboutFragment - Displays bakery information and SDG 12 details
 * Demonstrates Fragment lifecycle methods
 * Uses ScrollView with LinearLayout and HorizontalScrollView
 */
class AboutFragment : Fragment() {

    // Tag for lifecycle logging
    private val TAG = "AboutFragment"

    /**
     * UNIT 4: Fragment lifecycle - onAttach
     * Called when fragment is first attached to its context
     */
    override fun onAttach(context: Context) {
        super.onAttach(context)
        Log.d(TAG, "onAttach: AboutFragment attached to activity")
    }

    /**
     * UNIT 4: Fragment lifecycle - onCreateView
     * Called to create the fragment's view hierarchy
     */
    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        Log.d(TAG, "onCreateView: Creating AboutFragment view")

        // Inflate the fragment layout
        val view = inflater.inflate(R.layout.fragment_about, container, false)
        
        // Setup Call Button
        view.findViewById<android.widget.ImageButton>(R.id.btnCallBakery)?.setOnClickListener {
            val dialIntent = android.content.Intent(android.content.Intent.ACTION_DIAL).apply {
                data = android.net.Uri.parse("tel:7810090778")
            }
            startActivity(dialIntent)
        }
        
        // Setup Email Button
        view.findViewById<android.widget.ImageButton>(R.id.btnEmailBakery)?.setOnClickListener {
            val emailIntent = android.content.Intent(android.content.Intent.ACTION_SENDTO).apply {
                data = android.net.Uri.parse("mailto:aurovillebakery@gmail.com")
                putExtra(android.content.Intent.EXTRA_SUBJECT, "Inquiry from Auroville Bakery App")
            }
            startActivity(emailIntent)
        }

        // Setup Instagram Button
        view.findViewById<android.widget.ImageButton>(R.id.btnInstagram)?.setOnClickListener {
            val instaIntent = android.content.Intent(android.content.Intent.ACTION_VIEW).apply {
                data = android.net.Uri.parse("https://instagram.com/aurovillebakery") // Replace with actual handle
            }
            startActivity(instaIntent)
        }
        
        return view
    }

    /**
     * UNIT 4: Fragment lifecycle - onDetach
     * Called when the fragment is detached from its host activity
     */
    override fun onDetach() {
        super.onDetach()
        Log.d(TAG, "onDetach: AboutFragment detached from activity")
    }
}
