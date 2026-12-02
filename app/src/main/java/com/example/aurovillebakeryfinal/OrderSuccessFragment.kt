package com.example.aurovillebakeryfinal

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.animation.OvershootInterpolator
import android.widget.ImageView
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

class OrderSuccessFragment : Fragment() {

    override fun onCreateView(
        inflater: LayoutInflater, container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        val view = inflater.inflate(R.layout.fragment_order_success, container, false)
        val ivSuccessTick = view.findViewById<ImageView>(R.id.ivSuccessTick)
        
        // Initial setup for animation
        ivSuccessTick.scaleX = 0f
        ivSuccessTick.scaleY = 0f
        ivSuccessTick.alpha = 0f
        
        // Wait a small moment before animating
        viewLifecycleOwner.lifecycleScope.launch {
            delay(150)
            ivSuccessTick.animate()
                .scaleX(1f)
                .scaleY(1f)
                .alpha(1f)
                .setDuration(600)
                .setInterpolator(OvershootInterpolator(1.5f))
                .start()
                
            // Wait 3 seconds, then return to Home
            delay(3000)
            if (isAdded) {
                parentFragmentManager.popBackStack(null, androidx.fragment.app.FragmentManager.POP_BACK_STACK_INCLUSIVE)
                parentFragmentManager.beginTransaction()
                    .replace(R.id.fragmentContainer, HomeFragment(), "HomeFragment")
                    .commit()
            }
        }

        return view
    }
}
