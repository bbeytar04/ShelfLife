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
import androidx.appcompat.widget.SearchView
import android.widget.Spinner
import android.widget.ArrayAdapter
import android.widget.AdapterView

import androidx.lifecycle.lifecycleScope
import com.berra.shelflife.database.AppDatabase
import com.berra.shelflife.database.toEntity
import kotlinx.coroutines.launch

import com.berra.shelflife.database.toProduct
import android.util.Log
import android.widget.RadioGroup
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.widget.RadioButton


class ProductListFragment : Fragment() {

    private lateinit var auth: FirebaseAuth
    private lateinit var firestore: FirebaseFirestore
    private var productsListener: ListenerRegistration? = null
    private var allProducts = listOf<Product>()
     private var selectedProductStatus = "ACTIVE"

    private var hasReceivedServerData = false
    private var selectedCategory = "Tüm Kategoriler"
    private var selectedLocation = "Tüm Konumlar"

    private var selectedSort = "Son Kullanma: En Yakın → En Uzak"

    private lateinit var recyclerView: RecyclerView
    private var searchQuery = ""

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

        val statusRadioGroup =
            view.findViewById<RadioGroup>(R.id.radioGroupProductStatus)


        val activeTab = view.findViewById<RadioButton>(R.id.radioActiveProducts)
        val consumedTab = view.findViewById<RadioButton>(R.id.radioConsumedProducts)
        val wastedTab = view.findViewById<RadioButton>(R.id.radioWastedProducts)

        fun updateTabAppearance() {
            listOf(activeTab, consumedTab, wastedTab).forEach { tab ->
                val isSelected = tab.isChecked

                val background = GradientDrawable().apply {
                    shape = GradientDrawable.RECTANGLE
                    cornerRadius = 12f * resources.displayMetrics.density
                    setColor(
                        if (isSelected) Color.rgb(112, 82, 173)
                        else Color.rgb(242, 242, 242)
                    )
                }

                tab.background = background
                tab.setTextColor(
                    if (isSelected) Color.WHITE
                    else Color.rgb(51, 51, 51)
                )
            }
        }

        updateTabAppearance()


        statusRadioGroup.setOnCheckedChangeListener { _, checkedId ->
            selectedProductStatus = when (checkedId) {
                R.id.radioConsumedProducts -> "CONSUMED"
                R.id.radioWastedProducts -> "WASTED"
                else -> "ACTIVE"
            }

            updateTabAppearance()

            val sortSpinner =
                view.findViewById<Spinner>(R.id.spinnerSortProducts)

            val options = when (selectedProductStatus) {
                "CONSUMED" -> listOf(
                    "Tüketim: En Yeni → En Eski",
                    "Tüketim: En Eski → En Yeni"
                )

                "WASTED" -> listOf(
                    "İsraf: En Yeni → En Eski",
                    "İsraf: En Eski → En Yeni"
                )

                else -> listOf(
                    "Son Kullanma: En Yakın → En Uzak",
                    "Son Kullanma: En Uzak → En Yakın"
                )
            }

            val adapter = ArrayAdapter(
                requireContext(),
                android.R.layout.simple_spinner_item,
                options
            )

            adapter.setDropDownViewResource(
                android.R.layout.simple_spinner_dropdown_item
            )

            sortSpinner.adapter = adapter
            selectedSort = options[0]

            updateProductList()
        }

        auth = FirebaseAuth.getInstance()
        firestore = FirebaseFirestore.getInstance()

        val addProductButton =
            view.findViewById<Button>(R.id.buttonAddProduct)

        addProductButton.setOnClickListener {
            findNavController().navigate(
                R.id.action_productListFragment_to_addProductFragment
            )
        }

         recyclerView =
            view.findViewById<RecyclerView>(
                R.id.recyclerViewProducts
            )

        val categorySpinner =
            view.findViewById<Spinner>(
                R.id.spinnerCategoryFilter
            )

        val categoryOptions = listOf(
            "Tüm Kategoriler",
            "Food",
            "Cosmetic",
            "Cleaning"
        )

        val categoryAdapter = ArrayAdapter(
            requireContext(),
            android.R.layout.simple_spinner_item,
            categoryOptions
        )

        categoryAdapter.setDropDownViewResource(
            android.R.layout.simple_spinner_dropdown_item
        )

        categorySpinner.adapter = categoryAdapter
        val locationSpinner =
            view.findViewById<Spinner>(
                R.id.spinnerLocationFilter
            )

        val locationOptions = listOf(
            "Tüm Konumlar",
            "Fridge",
            "Freezer",
            "Pantry",
            "Bathroom"
        )

        val locationAdapter = ArrayAdapter(
            requireContext(),
            android.R.layout.simple_spinner_item,
            locationOptions
        )

        locationAdapter.setDropDownViewResource(
            android.R.layout.simple_spinner_dropdown_item
        )

        locationSpinner.adapter = locationAdapter

        val sortSpinner =
            view.findViewById<Spinner>(
                R.id.spinnerSortProducts
            )

        val sortOptions = listOf(
            "Son Kullanma: En Yakın → En Uzak",
            "Son Kullanma: En Uzak → En Yakın",
            "Tüketim: En Yeni → En Eski",
            "Tüketim: En Eski → En Yeni"
        )

        val sortAdapter = ArrayAdapter(
            requireContext(),
            android.R.layout.simple_spinner_item,
            sortOptions
        )

        sortAdapter.setDropDownViewResource(
            android.R.layout.simple_spinner_dropdown_item
        )

        sortSpinner.adapter = sortAdapter


        fun updateSortOptions() {
            val options = when (selectedProductStatus) {
                "CONSUMED" -> listOf(
                    "Tüketim: En Yeni → En Eski",
                    "Tüketim: En Eski → En Yeni"
                )

                "WASTED" -> listOf(
                    "İsraf: En Yeni → En Eski",
                    "İsraf: En Eski → En Yeni"
                )

                else -> listOf(
                    "Son Kullanma: En Yakın → En Uzak",
                    "Son Kullanma: En Uzak → En Yakın"
                )
            }

            sortAdapter.clear()
            sortAdapter.addAll(options)
            sortAdapter.notifyDataSetChanged()
            sortSpinner.setSelection(0)
        }


        sortSpinner.onItemSelectedListener =
            object : AdapterView.OnItemSelectedListener {

                override fun onItemSelected(
                    parent: AdapterView<*>?,
                    view: View?,
                    position: Int,
                    id: Long
                ) {
                    selectedSort = parent?.getItemAtPosition(position)?.toString().orEmpty()
                    updateProductList()
                }

                override fun onNothingSelected(parent: AdapterView<*>?) {
                }
            }

        val searchView =
            view.findViewById<SearchView>(
                R.id.searchViewProducts
            )

        locationSpinner.onItemSelectedListener =
            object : AdapterView.OnItemSelectedListener {

                override fun onItemSelected(
                    parent: AdapterView<*>?,
                    view: View?,
                    position: Int,
                    id: Long
                ) {
                    selectedLocation = locationOptions[position]
                    updateProductList()

                }

                override fun onNothingSelected(parent: AdapterView<*>?) {
                }
            }


        categorySpinner.onItemSelectedListener =
            object : AdapterView.OnItemSelectedListener {

                override fun onItemSelected(
                    parent: AdapterView<*>?,
                    view: View?,
                    position: Int,
                    id: Long
                ) {
                    selectedCategory = categoryOptions[position]
                    updateProductList()

                }

                override fun onNothingSelected(parent: AdapterView<*>?) {
                }
            }

        recyclerView.layoutManager =
            LinearLayoutManager(requireContext())

        searchView.setOnQueryTextListener(
            object : SearchView.OnQueryTextListener {

                override fun onQueryTextSubmit(query: String?): Boolean {
                    return false
                }

                override fun onQueryTextChange(newText: String?): Boolean {
                    searchQuery = newText.orEmpty()
                    updateProductList()

                        return true
                    }
            }
        )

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


        viewLifecycleOwner.lifecycleScope.launch {
            val database = AppDatabase.getDatabase(requireContext())
            val cachedProducts = database.productDao()
                .getProductsByUser(uid)


            if (!hasReceivedServerData && view != null) {
                allProducts = cachedProducts.map { it.toProduct() }

                Log.d(
                    "ShelfLifeRoom",
                    "Room'dan ${allProducts.size} ürün okundu"
                )

                updateProductList()
            }


        }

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

                    val firestoreProducts = querySnapshot.documents.mapNotNull { document ->
                        document.toObject(Product::class.java)
                    }

                    allProducts = firestoreProducts
                    updateProductList()


                    if (!querySnapshot.metadata.isFromCache) {
                        hasReceivedServerData = true

                        val productsToSave = firestoreProducts.map { it.toEntity() }

                        viewLifecycleOwner.lifecycleScope.launch {
                            val database = AppDatabase.getDatabase(requireContext())
                            val productDao = database.productDao()

                            productDao.replaceProductsForUser(uid, productsToSave)
                        }
                    }
                }


            }
    }

    private fun updateProductList() {

        val filteredProducts = allProducts.filter { product ->


            when (selectedProductStatus) {
                "ACTIVE" -> {
                    if (product.consumedAt != null || product.wastedAt != null) {
                        return@filter false
                    }
                }

                "CONSUMED" -> {
                    if (product.consumedAt == null || product.wastedAt != null) {
                        return@filter false
                    }
                }

                "WASTED" -> {
                    if (product.wastedAt == null) {
                        return@filter false
                    }
                }
            }



            val matchesSearch = product.name.contains(
                searchQuery,
                ignoreCase = true
            )

            val matchesCategory =
                selectedCategory == "Tüm Kategoriler" ||
                        product.category.name.equals(
                            selectedCategory,
                            ignoreCase = true
                        )

            val matchesLocation =
                selectedLocation == "Tüm Konumlar" ||
                        product.location.name.equals(
                            selectedLocation,
                            ignoreCase = true
                        )

            matchesSearch && matchesCategory && matchesLocation

        }.let { products ->

            when {

                selectedProductStatus == "WASTED" &&
                        selectedSort == "İsraf: En Eski → En Yeni" -> {
                    products.sortedBy { it.wastedAt ?: 0L }
                }

                selectedProductStatus == "WASTED" -> {
                    products.sortedByDescending { it.wastedAt ?: 0L }
                }

                selectedProductStatus == "WASTED" &&
                        selectedSort == "İsraf: En Eski → En Yeni" -> {
                    products.sortedBy { it.wastedAt ?: 0L }
                }

                selectedProductStatus == "WASTED" -> {
                    products.sortedByDescending { it.wastedAt ?: 0L }
                }
                selectedProductStatus == "CONSUMED" &&
                        selectedSort == "Tüketim: En Eski → En Yeni" -> {
                    products.sortedBy { it.consumedAt ?: 0L }
                }

                selectedProductStatus == "CONSUMED" -> {
                    products.sortedByDescending { it.consumedAt ?: 0L }
                }

                selectedSort == "Son Kullanma: En Yakın → En Uzak" -> {
                    products.sortedBy { it.expiryDate }
                }

                else -> {
                    products.sortedByDescending { it.expiryDate }
                }
            }
        }

        recyclerView.adapter = ProductAdapter(filteredProducts) { product ->
            val bundle = Bundle()
            bundle.putString("productId", product.id)

            findNavController().navigate(
                R.id.action_productListFragment_to_productDetailFragment,
                bundle
            )
        }
    }

    override fun onDestroyView() {
        super.onDestroyView()

        productsListener?.remove()
        productsListener = null
    }
}