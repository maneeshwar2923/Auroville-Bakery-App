package com.example.aurovillebakeryfinal

import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.EditText
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import io.github.jan.supabase.auth.auth
import io.github.jan.supabase.postgrest.postgrest
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * ProfileFragment — premium redesign with avatar, stat cards, crumbs progress bar.
 */
class ProfileFragment : Fragment() {

    private val TAG = "ProfileFragment"
    private val CRUMBS_REWARD_THRESHOLD = 100
    private val CRUMBS_REWARD_AMOUNT = 50

    @Serializable
    private data class ProfileUpdate(
        @SerialName("full_name") val fullName: String,
        val phone: String
    )

    @Serializable
    private data class ProfileInsert(
        val id: String,
        @SerialName("full_name") val fullName: String,
        val email: String,
        val phone: String,
        val crumbs: Int = 0
    )

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        val view = inflater.inflate(R.layout.fragment_profile, container, false)
        loadProfile(view)
        return view
    }

    private fun loadProfile(view: View) {
        val etName = view.findViewById<EditText>(R.id.etProfileName)
        val etPhone = view.findViewById<EditText>(R.id.etProfilePhone)
        val tvNameStatic = view.findViewById<TextView>(R.id.tvProfileNameStatic)
        val tvPhoneStatic = view.findViewById<TextView>(R.id.tvProfilePhoneStatic)
        val vsName = view.findViewById<android.widget.ViewSwitcher>(R.id.vsName)
        val vsPhone = view.findViewById<android.widget.ViewSwitcher>(R.id.vsPhone)
        val ivEditName = view.findViewById<android.widget.ImageView>(R.id.ivEditName)
        val ivEditPhone = view.findViewById<android.widget.ImageView>(R.id.ivEditPhone)
        val btnSave = view.findViewById<View>(R.id.btnSaveProfile)
        val btnLogout = view.findViewById<View>(R.id.btnLogout)

        ivEditName.setOnClickListener {
            if (vsName.currentView == tvNameStatic) {
                vsName.showNext()
                etName.requestFocus()
            }
        }

        ivEditPhone.setOnClickListener {
            if (vsPhone.currentView == tvPhoneStatic) {
                vsPhone.showNext()
                etPhone.requestFocus()
            }
        }

        btnSave.setOnClickListener {
            viewLifecycleOwner.lifecycleScope.launch {
                btnSave.isEnabled = false
                try {
                    val user = SupabaseManager.client.auth.currentUserOrNull() ?: return@launch
                    val userId = user.id
                    val email = user.email ?: ""

                    val newName = etName.text.toString().trim()
                    val newPhone = etPhone.text.toString().trim()

                    withContext(Dispatchers.IO) {
                        val updatedRows = SupabaseManager.client.postgrest["profiles"]
                            .update(ProfileUpdate(fullName = newName, phone = newPhone)) {
                                filter { eq("id", userId) }
                                select()
                            }.decodeList<UserProfile>()

                        if (updatedRows.isEmpty()) {
                            SupabaseManager.client.postgrest["profiles"].insert(
                                ProfileInsert(id = userId, fullName = newName, email = email, phone = newPhone)
                            )
                        }
                    }

                    Toast.makeText(context, "Profile saved!", Toast.LENGTH_SHORT).show()

                    // Update header name + initials
                    val tvHeaderName = view.findViewById<TextView>(R.id.tvHeaderName)
                    val tvInitials = view.findViewById<TextView>(R.id.tvAvatarInitials)
                    tvHeaderName.text = newName.ifEmpty { "Your Name" }
                    tvInitials.text = initials(newName)

                    tvNameStatic.text = newName.ifEmpty { "Not set" }
                    tvPhoneStatic.text = newPhone.ifEmpty { "Not set" }
                    if (vsName.currentView == etName) vsName.showPrevious()
                    if (vsPhone.currentView == etPhone) vsPhone.showPrevious()

                } catch (e: Exception) {
                    Toast.makeText(context, "Error saving: ${e.message}", Toast.LENGTH_LONG).show()
                } finally {
                    btnSave.isEnabled = true
                }
            }
        }

        btnLogout.setOnClickListener {
            viewLifecycleOwner.lifecycleScope.launch {
                try {
                    SupabaseManager.client.auth.signOut()
                    SessionHelper.clearSession(requireContext())
                    val intent = android.content.Intent(requireContext(), LoginActivity::class.java)
                    intent.putExtra("is_logged_out", true)
                    intent.flags = android.content.Intent.FLAG_ACTIVITY_NEW_TASK or android.content.Intent.FLAG_ACTIVITY_CLEAR_TASK
                    startActivity(intent)
                } catch (e: Exception) {
                    Toast.makeText(context, "Error logging out", Toast.LENGTH_SHORT).show()
                }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        refreshProfileData()
    }

    private fun refreshProfileData() {
        val view = view ?: return

        val tvEmail = view.findViewById<TextView>(R.id.tvProfileEmail)
        val tvHeaderName = view.findViewById<TextView>(R.id.tvHeaderName)
        val tvInitials = view.findViewById<TextView>(R.id.tvAvatarInitials)
        val etName = view.findViewById<EditText>(R.id.etProfileName)
        val etPhone = view.findViewById<EditText>(R.id.etProfilePhone)
        val tvNameStatic = view.findViewById<TextView>(R.id.tvProfileNameStatic)
        val tvPhoneStatic = view.findViewById<TextView>(R.id.tvProfilePhoneStatic)

        // Stats views
        val tvStatCrumbs = view.findViewById<TextView>(R.id.tvStatCrumbs)
        val tvStatOrders = view.findViewById<TextView>(R.id.tvStatOrders)
        val tvStatSpent = view.findViewById<TextView>(R.id.tvStatSpent)
        val pbCrumbs = view.findViewById<ProgressBar>(R.id.pbCrumbs)
        val tvCrumbsProgress = view.findViewById<TextView>(R.id.tvCrumbsProgress)
        val tvCrumbsRewardLabel = view.findViewById<TextView>(R.id.tvCrumbsRewardLabel)

        viewLifecycleOwner.lifecycleScope.launch {
            try {
                val userId = SupabaseManager.client.auth.currentUserOrNull()?.id ?: return@launch
                val userEmail = SupabaseManager.client.auth.currentUserOrNull()?.email ?: ""

                // Load profile + orders in parallel
                val profile = withContext(Dispatchers.IO) {
                    SupabaseManager.client.postgrest["profiles"]
                        .select { filter { eq("id", userId) } }
                        .decodeSingleOrNull<UserProfile>()
                }

                val orders = withContext(Dispatchers.IO) {
                    try {
                        SupabaseManager.client.postgrest["orders"]
                            .select { filter { eq("user_id", userId) } }
                            .decodeList<Order>()
                    } catch (e: Exception) {
                        emptyList()
                    }
                }

                // Populate email header
                tvEmail.text = userEmail

                if (profile != null) {
                    val name = profile.fullName.ifEmpty { "Bakery Member" }
                    tvHeaderName.text = name
                    tvInitials.text = initials(name)
                    tvNameStatic.text = profile.fullName.ifEmpty { "Not set" }
                    tvPhoneStatic.text = profile.phone.ifEmpty { "Not set" }
                    if (etName.text.isEmpty() && !profile.fullName.isNullOrBlank()) etName.setText(profile.fullName)
                    if (etPhone.text.isEmpty() && !profile.phone.isNullOrBlank()) etPhone.setText(profile.phone)

                    // Member since
                    val tvMemberSince = view.findViewById<TextView>(R.id.tvMemberSince)
                    try {
                        val createdAt = profile.createdAt
                        if (createdAt.isNotEmpty()) {
                            val year = createdAt.substring(0, 4)
                            tvMemberSince?.text = "Member since $year"
                        }
                    } catch (_: Exception) {}

                    // Crumbs stat
                    val crumbs = profile.crumbs
                    tvStatCrumbs.text = crumbs.toString()

                    // Progress bar (cycles every CRUMBS_REWARD_THRESHOLD)
                    val progressInCycle = crumbs % CRUMBS_REWARD_THRESHOLD
                    pbCrumbs.max = CRUMBS_REWARD_THRESHOLD
                    pbCrumbs.progress = progressInCycle
                    tvCrumbsProgress.text = "$progressInCycle / $CRUMBS_REWARD_THRESHOLD"
                    tvCrumbsRewardLabel.text =
                        "Collect $CRUMBS_REWARD_THRESHOLD crumbs to unlock \u20b9$CRUMBS_REWARD_AMOUNT off!"
                } else {
                    tvHeaderName.text = "Bakery Member"
                    tvInitials.text = initials(userEmail)
                    tvEmail.text = userEmail
                }

                // Orders stats
                val orderCount = orders.size
                val totalSpent = orders.sumOf { it.totalAmount }
                tvStatOrders.text = orderCount.toString()
                tvStatSpent.text = "₹${totalSpent.toInt()}"

            } catch (e: Exception) {
                Log.e(TAG, "Error loading profile: ${e.message}")
            }
        }
    }

    /** Returns up to 2 uppercase initials from a name or email. */
    private fun initials(name: String): String {
        val cleaned = name.trim()
        if (cleaned.isEmpty()) return "?"
        val parts = cleaned.split(" ", "@").filter { it.isNotEmpty() }
        return when {
            parts.size >= 2 -> "${parts[0].first().uppercaseChar()}${parts[1].first().uppercaseChar()}"
            parts.size == 1 -> parts[0].take(2).uppercase()
            else -> "?"
        }
    }
}
