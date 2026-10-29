package com.berra.shelflife.ui.products

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Button
import android.widget.Toast
import androidx.fragment.app.Fragment
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.berra.shelflife.R
import com.berra.shelflife.adapter.ProductAdapter
import com.berra.shelflife.model.Product
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration

class ProductListFragment : Fragment() {

    private lateinit var auth: FirebaseAuth
    private lateinit var firestore: FirebaseFirestore
    private var productsListener: ListenerRegistration? = null

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {

        return inflater.inflate(
            R.layout.fragment_product_list,
            container,
            false
        )
    }

    override fun onViewCreated(
        view: View,
        savedInstanceState: Bundle?
    ) {
        super.onViewCreated(view, savedInstanceState)

        auth = FirebaseAuth.getInstance()
        firestore = FirebaseFirestore.getInstance()

        val addProductButton =
            view.findViewById<Button>(R.id.buttonAddProduct)

        addProductButton.setOnClickListener {
            findNavController().navigate(
                R.id.action_productListFragment_to_addProductFragment
            )
        }

        val recyclerView =
            view.findViewById<RecyclerView>(R.id.recyclerViewProducts)

        recyclerView.layoutManager =
            LinearLayoutManager(requireContext())

        val currentUser = auth.currentUser

        if (currentUser == null) {
            Toast.makeText(
                requireContext(),
                "Kullanıcı oturumu bulunamadı",
                Toast.LENGTH_SHORT
            ).show()

            return
        }

        val uid = currentUser.uid
        productsListener = firestore
            .collection("users")
            .document(uid)
            .collection("products")
            .addSnapshotListener { querySnapshot, exception ->

                if (exception != null) {
                    Toast.makeText(
                        requireContext(),
                        "Ürünler alınamadı: ${exception.message}",
                        Toast.LENGTH_LONG
                    ).show()

                    return@addSnapshotListener
                }

                if (querySnapshot != null) {

                    val productList = querySnapshot.documents.mapNotNull { document ->
                        document.toObject(Product::class.java)
                    }

                    val productAdapter = ProductAdapter(productList) { product ->

                        val bundle = Bundle()
                        bundle.putString("productId", product.id)

                        findNavController().navigate(
                            R.id.action_productListFragment_to_productDetailFragment,
                            bundle
                        )
                    }

                    recyclerView.adapter = productAdapter
                }
            }
    }

    override fun onDestroyView() {
        super.onDestroyView()

        productsListener?.remove()
        productsListener = null
    }
}