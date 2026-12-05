
package com.berra.shelflife.ui.household

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ProgressBar
import android.widget.TextView
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.berra.shelflife.R
import com.berra.shelflife.adapter.PendingJoinRequestsAdapter
import com.berra.shelflife.model.HouseholdJoinRequest
import com.berra.shelflife.repository.HouseholdRepository

class PendingJoinRequestsFragment : Fragment() {

    private val householdRepository = HouseholdRepository()

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        return inflater.inflate(
            R.layout.fragment_pending_join_requests,
            container,
            false
        )
    }

    override fun onViewCreated(
        view: View,
        savedInstanceState: Bundle?
    ) {
        super.onViewCreated(view, savedInstanceState)

        val recyclerView = view.findViewById<RecyclerView>(
            R.id.recyclerViewPendingRequests
        )

        val progressBar = view.findViewById<ProgressBar>(
            R.id.progressBarPendingRequests
        )

        val emptyText = view.findViewById<TextView>(
            R.id.textViewEmptyRequests
        )

        recyclerView.layoutManager = LinearLayoutManager(requireContext())

        progressBar.visibility = View.VISIBLE
        emptyText.visibility = View.GONE

        householdRepository.getOwnedHouseholdId(
            onSuccess = { householdId ->

                if (this.view == null) return@getOwnedHouseholdId

                if (householdId == null) {
                    progressBar.visibility = View.GONE
                    emptyText.text =
                        "Sahibi olduğunuz bir ortak ev bulunamadı."
                    emptyText.visibility = View.VISIBLE
                } else {
                    loadPendingRequests(
                        householdId,
                        recyclerView,
                        progressBar,
                        emptyText
                    )
                }
            },
            onError = { message ->
                if (this.view != null) {
                    progressBar.visibility = View.GONE
                    emptyText.text = message
                    emptyText.visibility = View.VISIBLE
                }
            }
        )
    }

    private fun loadPendingRequests(
        householdId: String,
        recyclerView: RecyclerView,
        progressBar: ProgressBar,
        emptyText: TextView
    ) {
        progressBar.visibility = View.VISIBLE

        householdRepository.getPendingJoinRequests(
            householdId = householdId,

            onSuccess = { requests ->
                if (view == null) return@getPendingJoinRequests

                progressBar.visibility = View.GONE

                recyclerView.adapter = PendingJoinRequestsAdapter(
                    requests = requests,

                    onApproveClick = { request ->
                        processRequest(
                            householdId = householdId,
                            request = request,
                            approve = true,
                            recyclerView = recyclerView,
                            progressBar = progressBar,
                            emptyText = emptyText
                        )
                    },

                    onRejectClick = { request ->
                        processRequest(
                            householdId = householdId,
                            request = request,
                            approve = false,
                            recyclerView = recyclerView,
                            progressBar = progressBar,
                            emptyText = emptyText
                        )
                    }
                )

                emptyText.text = "Bekleyen katılma isteği bulunmuyor."
                emptyText.visibility =
                    if (requests.isEmpty()) View.VISIBLE else View.GONE
            },

            onError = { message ->
                if (view != null) {
                    progressBar.visibility = View.GONE
                    emptyText.text = message
                    emptyText.visibility = View.VISIBLE
                }
            }
        )
    }

    private fun processRequest(
        householdId: String,
        request: HouseholdJoinRequest,
        approve: Boolean,
        recyclerView: RecyclerView,
        progressBar: ProgressBar,
        emptyText: TextView
    ) {
        // Aynı isteğe art arda basılmasını önle.
        recyclerView.isEnabled = false
        progressBar.visibility = View.VISIBLE

        val onSuccess: () -> Unit = {
            if (view != null && isAdded) {
                Toast.makeText(
                    requireContext(),
                    if (approve) {
                        "Katılma isteği onaylandı."
                    } else {
                        "Katılma isteği reddedildi."
                    },
                    Toast.LENGTH_SHORT
                ).show()

                recyclerView.isEnabled = true

                loadPendingRequests(
                    householdId,
                    recyclerView,
                    progressBar,
                    emptyText
                )
            }
        }

        val onError: (String) -> Unit = { message ->
            if (view != null && isAdded) {
                recyclerView.isEnabled = true
                progressBar.visibility = View.GONE

                Toast.makeText(
                    requireContext(),
                    message,
                    Toast.LENGTH_LONG
                ).show()
            }
        }

        if (approve) {
            householdRepository.approveJoinRequest(
                householdId = householdId,
                userId = request.userId,
                onSuccess = onSuccess,
                onError = onError
            )
        } else {
            householdRepository.rejectJoinRequest(
                householdId = householdId,
                userId = request.userId,
                onSuccess = onSuccess,
                onError = onError
            )
        }
    }
}
