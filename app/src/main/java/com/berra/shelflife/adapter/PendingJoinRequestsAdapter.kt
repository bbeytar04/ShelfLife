
package com.berra.shelflife.adapter

import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.TextView
import androidx.recyclerview.widget.RecyclerView
import com.berra.shelflife.R
import com.berra.shelflife.model.HouseholdJoinRequest

class PendingJoinRequestsAdapter(
    private val requests: List<HouseholdJoinRequest>,
    private val onApproveClick: (HouseholdJoinRequest) -> Unit,
    private val onRejectClick: (HouseholdJoinRequest) -> Unit
) : RecyclerView.Adapter<PendingJoinRequestsAdapter.RequestViewHolder>() {

    class RequestViewHolder(itemView: View) :
        RecyclerView.ViewHolder(itemView) {

        val userText: TextView =
            itemView.findViewById(R.id.textViewRequestUser)

        val emailText: TextView =
            itemView.findViewById(R.id.textViewRequestEmail)

        val statusText: TextView =
            itemView.findViewById(R.id.textViewRequestStatus)

        val approveButton: Button =
            itemView.findViewById(R.id.buttonApproveRequest)

        val rejectButton: Button =
            itemView.findViewById(R.id.buttonRejectRequest)
    }

    override fun onCreateViewHolder(
        parent: ViewGroup,
        viewType: Int
    ): RequestViewHolder {
        val view = LayoutInflater.from(parent.context)
            .inflate(
                R.layout.item_pending_join_request,
                parent,
                false
            )

        return RequestViewHolder(view)
    }

    override fun onBindViewHolder(
        holder: RequestViewHolder,
        position: Int
    ) {
        val request = requests[position]

        holder.userText.text =
            request.userName.ifBlank {
                "Kullanıcı bilgisi mevcut değil"
            }

        holder.emailText.text =
            request.userEmail.ifBlank {
                "Eski katılma isteği"
            }

        holder.statusText.text = "Onay bekliyor"

        holder.approveButton.setOnClickListener {
            onApproveClick(request)
        }

        holder.rejectButton.setOnClickListener {
            onRejectClick(request)
        }
    }

    override fun getItemCount(): Int = requests.size
}
