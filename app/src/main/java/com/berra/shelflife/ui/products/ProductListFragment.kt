
package com.berra.shelflife.ui.products

import android.content.Context
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.Bundle
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.AdapterView
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ProgressBar
import android.widget.RadioButton
import android.widget.RadioGroup
import android.widget.Spinner
import android.widget.TextView
import android.widget.Toast
import androidx.appcompat.widget.SearchView
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.findNavController
import androidx.recyclerview.widget.LinearLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.berra.shelflife.R
import com.berra.shelflife.adapter.ProductAdapter
import com.berra.shelflife.database.AppDatabase
import com.berra.shelflife.database.toEntity
import com.berra.shelflife.database.toProduct
import com.berra.shelflife.model.Product
import com.berra.shelflife.repository.HouseholdRepository
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.CollectionReference
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.ListenerRegistration
import kotlinx.coroutines.launch

class ProductListFragment : Fragment() {

    private lateinit var auth: FirebaseAuth
    private lateinit var firestore: FirebaseFirestore

    private val householdRepository = HouseholdRepository()

    private var productsListener: ListenerRegistration? = null
    private var activeProductsCollection: CollectionReference? = null

    private var allProducts = listOf<Product>()

    private var selectedProductStatus = "ACTIVE"
    private var selectedCategory = "ALL"
    private var selectedLocation = "ALL"
    private var selectedSort =
        "Son Kullanma: En Yakın → En Uzak"
    private var searchQuery = ""

    private var hasReceivedServerData = false

    private lateinit var recyclerView: RecyclerView
    private lateinit var progressBarProducts: ProgressBar
    private lateinit var textConnectionWarning: TextView
    private lateinit var layoutEmptyProducts: LinearLayout
    private lateinit var layoutProductsError: LinearLayout
    private lateinit var textEmptyProducts: TextView
    private lateinit var textEmptyProductsDescription: TextView

    private lateinit var addProductButton:
            com.google.android.material.button.MaterialButton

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

        recyclerView =
            view.findViewById(R.id.recyclerViewProducts)

        progressBarProducts =
            view.findViewById(R.id.progressBarProducts)

        textConnectionWarning =
            view.findViewById(R.id.textConnectionWarning)

        layoutEmptyProducts =
            view.findViewById(R.id.layoutEmptyProducts)

        layoutProductsError =
            view.findViewById(R.id.layoutProductsError)

        textEmptyProducts =
            view.findViewById(R.id.textEmptyProducts)

        textEmptyProductsDescription =
            view.findViewById(R.id.textEmptyProductsDescription)

        addProductButton =
            view.findViewById(R.id.buttonAddProduct)

        recyclerView.layoutManager =
            LinearLayoutManager(requireContext())

        progressBarProducts.visibility = View.VISIBLE

        addProductButton.setOnClickListener {
            findNavController().navigate(
                R.id.action_productListFragment_to_addProductFragment
            )
        }

        view.findViewById<Button>(
            R.id.buttonRetryProducts
        ).setOnClickListener {
            layoutProductsError.visibility = View.GONE
            progressBarProducts.visibility = View.VISIBLE
            retryLoadingProducts()
        }

        val statusRadioGroup =
            view.findViewById<RadioGroup>(
                R.id.radioGroupProductStatus
            )

        val activeTab =
            view.findViewById<RadioButton>(
                R.id.radioActiveProducts
            )

        val consumedTab =
            view.findViewById<RadioButton>(
                R.id.radioConsumedProducts
            )

        val wastedTab =
            view.findViewById<RadioButton>(
                R.id.radioWastedProducts
            )

        fun updateTabAppearance() {
            listOf(
                activeTab,
                consumedTab,
                wastedTab
            ).forEach { tab ->

                val background = GradientDrawable().apply {
                    shape = GradientDrawable.RECTANGLE
                    cornerRadius =
                        12f * resources.displayMetrics.density

                    setColor(
                        if (tab.isChecked) {
                            Color.rgb(112, 82, 173)
                        } else {
                            Color.WHITE
                        }
                    )
                }

                tab.background = background

                tab.setTextColor(
                    if (tab.isChecked) {
                        Color.WHITE
                    } else {
                        Color.rgb(51, 51, 51)
                    }
                )
            }
        }

        val sortSpinner =
            view.findViewById<Spinner>(
                R.id.spinnerSortProducts
            )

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

            val adapter = ArrayAdapter(
                requireContext(),
                R.layout.item_filter_spinner,
                options
            )

            adapter.setDropDownViewResource(
                android.R.layout.simple_spinner_dropdown_item
            )

            sortSpinner.adapter = adapter
            selectedSort = options[0]
        }

        updateTabAppearance()
        updateSortOptions()
        updateStatusScreen()

        statusRadioGroup.setOnCheckedChangeListener {
                _, checkedId ->

            selectedProductStatus = when (checkedId) {
                R.id.radioConsumedProducts -> "CONSUMED"
                R.id.radioWastedProducts -> "WASTED"
                else -> "ACTIVE"
            }

            updateTabAppearance()
            updateStatusScreen()
            updateSortOptions()
            updateProductList()
        }

        sortSpinner.onItemSelectedListener =
            object : AdapterView.OnItemSelectedListener {

                override fun onItemSelected(
                    parent: AdapterView<*>?,
                    view: View?,
                    position: Int,
                    id: Long
                ) {
                    selectedSort =
                        parent?.getItemAtPosition(position)
                            ?.toString().orEmpty()

                    updateProductList()
                }

                override fun onNothingSelected(
                    parent: AdapterView<*>?
                ) {
                }
            }

        // Kategori seçenekleri Türkçe gösterilir,
        // filtreleme enum değerleriyle yapılır.
        val categorySpinner =
            view.findViewById<Spinner>(
                R.id.spinnerCategoryFilter
            )

        val categoryOptions = listOf(
            "Tüm Kategoriler",
            "Gıda",
            "Kozmetik",
            "Temizlik"
        )

        val categoryAdapter = ArrayAdapter(
            requireContext(),
            R.layout.item_filter_spinner,
            categoryOptions
        )

        categoryAdapter.setDropDownViewResource(
            android.R.layout.simple_spinner_dropdown_item
        )

        categorySpinner.adapter = categoryAdapter

        categorySpinner.onItemSelectedListener =
            object : AdapterView.OnItemSelectedListener {

                override fun onItemSelected(
                    parent: AdapterView<*>?,
                    view: View?,
                    position: Int,
                    id: Long
                ) {
                    selectedCategory = listOf(
                        "ALL",
                        "FOOD",
                        "COSMETIC",
                        "CLEANING"
                    )[position]

                    updateProductList()
                }

                override fun onNothingSelected(
                    parent: AdapterView<*>?
                ) {
                }
            }

        // Konum seçenekleri Türkçe gösterilir,
        // filtreleme enum değerleriyle yapılır.
        val locationSpinner =
            view.findViewById<Spinner>(
                R.id.spinnerLocationFilter
            )

        val locationOptions = listOf(
            "Tüm Konumlar",
            "Buzdolabı",
            "Dondurucu",
            "Kiler",
            "Banyo"
        )

        val locationAdapter = ArrayAdapter(
            requireContext(),
            R.layout.item_filter_spinner,
            locationOptions
        )

        locationAdapter.setDropDownViewResource(
            android.R.layout.simple_spinner_dropdown_item
        )

        locationSpinner.adapter = locationAdapter

        locationSpinner.onItemSelectedListener =
            object : AdapterView.OnItemSelectedListener {

                override fun onItemSelected(
                    parent: AdapterView<*>?,
                    view: View?,
                    position: Int,
                    id: Long
                ) {
                    selectedLocation = listOf(
                        "ALL",
                        "FRIDGE",
                        "FREEZER",
                        "PANTRY",
                        "BATHROOM"
                    )[position]

                    updateProductList()
                }

                override fun onNothingSelected(
                    parent: AdapterView<*>?
                ) {
                }
            }

        val searchView =
            view.findViewById<SearchView>(
                R.id.searchViewProducts
            )

        searchView.queryHint = "Ürün ara..."
        searchView.clearFocus()

        searchView.setOnQueryTextListener(
            object : SearchView.OnQueryTextListener {

                override fun onQueryTextSubmit(
                    query: String?
                ): Boolean {
                    return false
                }

                override fun onQueryTextChange(
                    newText: String?
                ): Boolean {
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

        startProductsLoading(currentUser.uid)
    }

    private fun updateStatusScreen() {

        addProductButton.visibility =
            if (selectedProductStatus == "ACTIVE") {
                View.VISIBLE
            } else {
                View.GONE
            }

        textEmptyProducts.text =
            when (selectedProductStatus) {

                "CONSUMED" ->
                    "Henüz tüketilen ürün bulunmuyor"

                "WASTED" ->
                    "Henüz israf edilen ürün bulunmuyor"

                else ->
                    "Henüz ürün eklemediniz"
            }

        textEmptyProductsDescription.text =
            when (selectedProductStatus) {

                "CONSUMED" ->
                    "Tükettim olarak işaretlediğiniz ürünler burada görünecek."

                "WASTED" ->
                    "İsraf Ettim olarak işaretlediğiniz ürünler burada görünecek."

                else ->
                    "Ürünlerinizi takip etmek için ilk ürününüzü ekleyin."
            }
    }

    private fun startProductsLoading(uid: String) {

        productsListener?.remove()
        productsListener = null

        activeProductsCollection = null
        allProducts = emptyList()
        hasReceivedServerData = false

        progressBarProducts.visibility = View.VISIBLE
        layoutProductsError.visibility = View.GONE
        recyclerView.visibility = View.GONE
        layoutEmptyProducts.visibility = View.GONE
        textConnectionWarning.visibility = View.GONE

        resolveProductsCollection(
            onSuccess = { collection ->

                if (
                    !isAdded ||
                    view == null ||
                    auth.currentUser?.uid != uid
                ) {
                    return@resolveProductsCollection
                }

                activeProductsCollection = collection

                val isPersonal =
                    collection.path == "users/$uid/products"

                if (isPersonal) {
                    viewLifecycleOwner.lifecycleScope.launch {

                        val cachedProducts =
                            AppDatabase
                                .getDatabase(requireContext())
                                .productDao()
                                .getProductsByUser(uid)

                        if (
                            isAdded &&
                            view != null &&
                            !hasReceivedServerData &&
                            activeProductsCollection?.path ==
                            collection.path &&
                            allProducts.isEmpty()
                        ) {
                            allProducts = cachedProducts.map {
                                it.toProduct()
                            }

                            if (cachedProducts.isNotEmpty()) {
                                textConnectionWarning.visibility =
                                    if (!isInternetAvailable()) {
                                        View.VISIBLE
                                    } else {
                                        View.GONE
                                    }

                                progressBarProducts.visibility =
                                    View.GONE

                                updateProductList()
                            }
                        }
                    }
                }

                productsListener =
                    collection.addSnapshotListener {
                            snapshot, exception ->

                        if (
                            !isAdded ||
                            view == null ||
                            activeProductsCollection?.path !=
                            collection.path
                        ) {
                            return@addSnapshotListener
                        }

                        if (exception != null) {

                            progressBarProducts.visibility =
                                View.GONE

                            layoutProductsError.visibility =
                                View.VISIBLE

                            recyclerView.visibility = View.GONE
                            layoutEmptyProducts.visibility = View.GONE
                            textConnectionWarning.visibility = View.GONE

                            Log.e(
                                "ShelfLifeFirestore",
                                "Ürünler yüklenemedi",
                                exception
                            )

                            return@addSnapshotListener
                        }

                        if (snapshot != null) {

                            val firestoreProducts =
                                snapshot.documents.mapNotNull {
                                    it.toObject(Product::class.java)
                                }

                            allProducts = firestoreProducts

                            progressBarProducts.visibility =
                                View.GONE

                            layoutProductsError.visibility =
                                View.GONE

                            textConnectionWarning.visibility =
                                if (
                                    !isInternetAvailable() &&
                                    snapshot.metadata.isFromCache
                                ) {
                                    View.VISIBLE
                                } else {
                                    View.GONE
                                }

                            if (!snapshot.metadata.isFromCache) {

                                hasReceivedServerData = true

                                if (isPersonal) {

                                    val productsToSave =
                                        firestoreProducts.map {
                                            it.toEntity()
                                        }

                                    viewLifecycleOwner.lifecycleScope.launch {
                                        AppDatabase
                                            .getDatabase(requireContext())
                                            .productDao()
                                            .replaceProductsForUser(
                                                uid,
                                                productsToSave
                                            )
                                    }
                                }
                            }

                            updateProductList()
                        }
                    }
            },

            onError = { message ->

                if (!isAdded || view == null) {
                    return@resolveProductsCollection
                }

                progressBarProducts.visibility = View.GONE
                layoutProductsError.visibility = View.VISIBLE
                recyclerView.visibility = View.GONE
                layoutEmptyProducts.visibility = View.GONE
                textConnectionWarning.visibility = View.GONE

                Toast.makeText(
                    requireContext(),
                    "Üyelik kontrolü başarısız: $message",
                    Toast.LENGTH_LONG
                ).show()
            }
        )
    }

    private fun updateProductList() {

        val filteredProducts = allProducts.filter { product ->

            when (selectedProductStatus) {

                "ACTIVE" -> {
                    if (
                        product.consumedAt != null ||
                        product.wastedAt != null
                    ) {
                        return@filter false
                    }
                }

                "CONSUMED" -> {
                    if (
                        product.consumedAt == null ||
                        product.wastedAt != null
                    ) {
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
                selectedCategory == "ALL" ||
                        product.category.name.equals(
                            selectedCategory,
                            ignoreCase = true
                        )

            val matchesLocation =
                selectedLocation == "ALL" ||
                        product.location.name.equals(
                            selectedLocation,
                            ignoreCase = true
                        )

            matchesSearch && matchesCategory && matchesLocation

        }.let { products ->

            when {

                selectedProductStatus == "WASTED" &&
                        selectedSort ==
                        "İsraf: En Eski → En Yeni" -> {

                    products.sortedBy {
                        it.wastedAt ?: 0L
                    }
                }

                selectedProductStatus == "WASTED" -> {
                    products.sortedByDescending {
                        it.wastedAt ?: 0L
                    }
                }

                selectedProductStatus == "CONSUMED" &&
                        selectedSort ==
                        "Tüketim: En Eski → En Yeni" -> {

                    products.sortedBy {
                        it.consumedAt ?: 0L
                    }
                }

                selectedProductStatus == "CONSUMED" -> {
                    products.sortedByDescending {
                        it.consumedAt ?: 0L
                    }
                }

                selectedSort ==
                        "Son Kullanma: En Yakın → En Uzak" -> {

                    products.sortedBy {
                        it.expiryDate
                    }
                }

                else -> {
                    products.sortedByDescending {
                        it.expiryDate
                    }
                }
            }
        }

        recyclerView.adapter =
            ProductAdapter(filteredProducts) { product ->

                val bundle = Bundle().apply {
                    putString("productId", product.id)
                }

                findNavController().navigate(
                    R.id.action_productListFragment_to_productDetailFragment,
                    bundle
                )
            }

        if (
            layoutProductsError.visibility == View.VISIBLE
        ) {
            recyclerView.visibility = View.GONE
            layoutEmptyProducts.visibility = View.GONE
        } else {
            val isEmpty = filteredProducts.isEmpty()

            recyclerView.visibility =
                if (isEmpty) View.GONE else View.VISIBLE

            layoutEmptyProducts.visibility =
                if (isEmpty) View.VISIBLE else View.GONE
        }
    }

    private fun isInternetAvailable(): Boolean {

        val connectivityManager =
            requireContext().getSystemService(
                Context.CONNECTIVITY_SERVICE
            ) as ConnectivityManager

        val network =
            connectivityManager.activeNetwork ?: return false

        val capabilities =
            connectivityManager.getNetworkCapabilities(
                network
            ) ?: return false

        return capabilities.hasCapability(
            NetworkCapabilities.NET_CAPABILITY_VALIDATED
        )
    }

    private fun resolveProductsCollection(
        onSuccess: (CollectionReference) -> Unit,
        onError: (String) -> Unit
    ) {
        val uid = auth.currentUser?.uid

        if (uid == null) {
            onError("Kullanıcı oturumu bulunamadı.")
            return
        }

        householdRepository.getMemberHouseholdId(
            onSuccess = { householdId ->

                val collection =
                    if (householdId != null) {

                        firestore.collection("households")
                            .document(householdId)
                            .collection("products")

                    } else {

                        firestore.collection("users")
                            .document(uid)
                            .collection("products")
                    }

                onSuccess(collection)
            },

            onError = { message ->
                onError(message)
            }
        )
    }

    private fun retryLoadingProducts() {
        val uid = auth.currentUser?.uid ?: return
        startProductsLoading(uid)
    }

    override fun onDestroyView() {
        productsListener?.remove()
        productsListener = null
        activeProductsCollection = null

        super.onDestroyView()
    }
}
