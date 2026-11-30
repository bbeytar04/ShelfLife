package com.berra.shelflife.ui.products

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.Spinner
import androidx.fragment.app.Fragment
import com.berra.shelflife.R
import com.berra.shelflife.model.ProductCategory
import com.berra.shelflife.model.ProductLocation
import android.app.DatePickerDialog
import android.widget.Button
import java.util.Calendar
import android.widget.EditText
import android.widget.Toast
import com.berra.shelflife.model.Product
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import androidx.navigation.fragment.findNavController


class AddProductFragment : Fragment() {

    private var editingProductId: String? = null

    private var purchaseDate: Long? = null
    private var expiryDate: Long? = null
    private var openedDate: Long? = null


    private lateinit var auth: FirebaseAuth
    private lateinit var firestore: FirebaseFirestore

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        return inflater.inflate(
            R.layout.fragment_add_product,
            container,
            false
        )
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        editingProductId = arguments?.getString("productId")

        auth = FirebaseAuth.getInstance()
        firestore = FirebaseFirestore.getInstance()

        val categorySpinner =
            view.findViewById<Spinner>(R.id.spinnerCategory)

        val locationSpinner =
            view.findViewById<Spinner>(R.id.spinnerLocation)

        val purchaseDateButton =
            view.findViewById<Button>(R.id.buttonPurchaseDate)

        val expiryDateButton =
            view.findViewById<Button>(R.id.buttonExpiryDate)

        val openedDateButton =
            view.findViewById<Button>(R.id.buttonOpenedDate)

        val productNameEditText =
            view.findViewById<EditText>(R.id.editTextProductName)

        val barcodeEditText =
            view.findViewById<EditText>(R.id.editTextBarcode)

        findNavController().currentBackStackEntry
            ?.savedStateHandle
            ?.getLiveData<String>("scanned_barcode")
            ?.observe(viewLifecycleOwner) { barcode ->
                barcodeEditText.setText(barcode)
            }

        val quantityEditText =
            view.findViewById<EditText>(R.id.editTextQuantity)

        val notesEditText =
            view.findViewById<EditText>(R.id.editTextNotes)

        val saveButton =
            view.findViewById<Button>(R.id.buttonSave)

        val scanBarcodeButton =
            view.findViewById<Button>(R.id.buttonScanBarcode)

        val categoryAdapter = ArrayAdapter(
            requireContext(),
            android.R.layout.simple_spinner_item,
            ProductCategory.entries
        )

        categoryAdapter.setDropDownViewResource(
            android.R.layout.simple_spinner_dropdown_item
        )

        categorySpinner.adapter = categoryAdapter

        val locationAdapter = ArrayAdapter(
            requireContext(),
            android.R.layout.simple_spinner_item,
            ProductLocation.entries
        )

        locationAdapter.setDropDownViewResource(
            android.R.layout.simple_spinner_dropdown_item
        )

        locationSpinner.adapter = locationAdapter


        val idToEdit = editingProductId
        val uid = auth.currentUser?.uid

        if (!idToEdit.isNullOrBlank() && uid != null) {

            saveButton.text = "Değişiklikleri Kaydet"

            firestore.collection("users")
                .document(uid)
                .collection("products")
                .document(idToEdit)
                .get()
                .addOnSuccessListener { document ->

                    if (!isAdded || view == null) return@addOnSuccessListener

                    val product = document.toObject(Product::class.java)

                    if (product != null) {
                        productNameEditText.setText(product.name)
                        barcodeEditText.setText(product.barcode ?: "")
                        quantityEditText.setText(product.quantity.toString())
                        notesEditText.setText(product.notes)

                        categorySpinner.setSelection(
                            ProductCategory.entries.indexOf(product.category)
                                .coerceAtLeast(0)
                        )

                        locationSpinner.setSelection(
                            ProductLocation.entries.indexOf(product.location)
                                .coerceAtLeast(0)
                        )

                        purchaseDate = product.purchaseDate
                        expiryDate = product.expiryDate

                        openedDate = product.openedDate

                        openedDateButton.text = openedDate?.let {
                            java.text.SimpleDateFormat(
                                "dd/MM/yyyy",
                                java.util.Locale.getDefault()
                            ).format(java.util.Date(it))
                        } ?: "Açılma Tarihi Seç (İsteğe Bağlı)"

                        purchaseDateButton.text =
                            purchaseDate?.let {
                                java.text.SimpleDateFormat(
                                    "dd/MM/yyyy",
                                    java.util.Locale.getDefault()
                                ).format(java.util.Date(it))
                            } ?: "Satın Alma Tarihi Seç"

                        expiryDateButton.text =
                            java.text.SimpleDateFormat(
                                "dd/MM/yyyy",
                                java.util.Locale.getDefault()
                            ).format(java.util.Date(product.expiryDate))
                    }
                }
                .addOnFailureListener { exception ->
                    if (!isAdded) return@addOnFailureListener

                    Toast.makeText(
                        requireContext(),
                        "Ürün bilgileri yüklenemedi: ${exception.message}",
                        Toast.LENGTH_LONG
                    ).show()
                }
        }


        scanBarcodeButton.setOnClickListener {
            findNavController().navigate(
                R.id.action_addProductFragment_to_barcodeScannerFragment
            )
        }



        purchaseDateButton.setOnClickListener {

            showDatePicker { selectedDate ->

                purchaseDate = selectedDate

                val calendar = Calendar.getInstance()
                calendar.timeInMillis = selectedDate

                val day = calendar.get(Calendar.DAY_OF_MONTH)
                val month = calendar.get(Calendar.MONTH) + 1
                val year = calendar.get(Calendar.YEAR)

                purchaseDateButton.text = "$day/$month/$year"
            }
        }

        expiryDateButton.setOnClickListener {

            showDatePicker { selectedDate ->

                expiryDate = selectedDate

                val calendar = Calendar.getInstance()
                calendar.timeInMillis = selectedDate

                val day = calendar.get(Calendar.DAY_OF_MONTH)
                val month = calendar.get(Calendar.MONTH) + 1
                val year = calendar.get(Calendar.YEAR)

                expiryDateButton.text = "$day/$month/$year"
            }
        }


        openedDateButton.setOnClickListener {
            showDatePicker { selectedDate ->
                openedDate = selectedDate

                openedDateButton.text = java.text.SimpleDateFormat(
                    "dd/MM/yyyy",
                    java.util.Locale.getDefault()
                ).format(java.util.Date(selectedDate))
            }
        }


        saveButton.setOnClickListener {

            val productName =
                productNameEditText.text.toString().trim()

            if (productName.isEmpty()) {
                productNameEditText.error = "Ürün adı boş bırakılamaz"
                return@setOnClickListener
            }

            if (expiryDate == null) {
                Toast.makeText(
                    requireContext(),
                    "Son kullanma tarihi seçmelisiniz",
                    Toast.LENGTH_SHORT
                ).show()

                return@setOnClickListener
            }

            val quantity =
                quantityEditText.text.toString().toDoubleOrNull() ?: 0.0

            val notes =
                notesEditText.text.toString().trim()

            val selectedCategory =
                categorySpinner.selectedItem as ProductCategory

            val selectedLocation =
                locationSpinner.selectedItem as ProductLocation

            val currentUser = auth.currentUser

            if (currentUser == null) {
                Toast.makeText(
                    requireContext(),
                    "Kullanıcı oturumu bulunamadı",
                    Toast.LENGTH_SHORT
                ).show()

                return@setOnClickListener
            }

            val uid = currentUser.uid


            val productDocument = firestore
                .collection("users")
                .document(uid)
                .collection("products")
                .let { products ->
                    editingProductId?.let { id ->
                        products.document(id)
                    } ?: products.document()
                }



            if (editingProductId != null) {

                val updates = mapOf(
                    "name" to productName,
                    "category" to selectedCategory,
                    "location" to selectedLocation,
                    "quantity" to quantity,
                    "purchaseDate" to purchaseDate,
                    "expiryDate" to expiryDate!!,
                    "openedDate" to openedDate,
                    "notes" to notes,
                    "barcode" to barcodeEditText.text.toString().trim().ifEmpty { null }
                )

                productDocument.update(updates)
                    .addOnSuccessListener {
                        if (!isAdded) return@addOnSuccessListener

                        Toast.makeText(
                            requireContext(),
                            "Ürün başarıyla güncellendi",
                            Toast.LENGTH_SHORT
                        ).show()

                        findNavController().popBackStack()
                    }
                    .addOnFailureListener { exception ->
                        if (!isAdded) return@addOnFailureListener

                        Toast.makeText(
                            requireContext(),
                            "Ürün güncellenemedi: ${exception.message}",
                            Toast.LENGTH_LONG
                        ).show()
                    }

            } else {

                val product = Product(
                    id = productDocument.id,
                    userId = uid,
                    name = productName,
                    category = selectedCategory,
                    location = selectedLocation,
                    quantity = quantity,
                    purchaseDate = purchaseDate,
                    expiryDate = expiryDate!!,
                    openedDate = openedDate,
                    notes = notes,
                    barcode = barcodeEditText.text.toString().trim().ifEmpty { null },
                    createdAt = System.currentTimeMillis()
                )

                val barcode = product.barcode

                fun saveNewProduct() {
                    productDocument.set(product)
                        .addOnSuccessListener {
                            if (!isAdded) return@addOnSuccessListener

                            Toast.makeText(
                                requireContext(),
                                "Ürün başarıyla kaydedildi",
                                Toast.LENGTH_SHORT
                            ).show()

                            findNavController().popBackStack()
                        }
                        .addOnFailureListener { exception ->
                            if (!isAdded) return@addOnFailureListener

                            Toast.makeText(
                                requireContext(),
                                "Ürün kaydedilemedi: ${exception.message}",
                                Toast.LENGTH_LONG
                            ).show()
                        }
                }

                if (barcode.isNullOrBlank()) {
                    saveNewProduct()
                } else {
                    FirebaseFirestore.getInstance()
                        .collection("users")
                        .document(uid)
                        .collection("products")
                        .whereEqualTo("barcode", barcode)
                        .get()
                        .addOnSuccessListener { documents ->
                            if (!isAdded) return@addOnSuccessListener

                            if (documents.isEmpty) {
                                saveNewProduct()
                            } else {
                                val existingDocument = documents.documents.first()
                                val existingQuantity =
                                    existingDocument.getDouble("quantity") ?: 0.0

                                androidx.appcompat.app.AlertDialog.Builder(requireContext())
                                    .setTitle("Ürün zaten kayıtlı")
                                    .setMessage(
                                        "Bu ürün zaten kayıtlı. Miktarı artırmak ister misiniz?"
                                    )
                                    .setPositiveButton("Miktarı Artır") { _, _ ->

                                        val incrementAmount = product.quantity

                                        existingDocument.reference.update(
                                            "quantity",
                                            com.google.firebase.firestore.FieldValue
                                                .increment(incrementAmount)
                                        )
                                            .addOnSuccessListener {
                                                if (!isAdded) return@addOnSuccessListener

                                                Toast.makeText(
                                                    requireContext(),
                                                    "Miktar artırıldı",
                                                    Toast.LENGTH_SHORT
                                                ).show()

                                                findNavController().popBackStack()
                                            }
                                            .addOnFailureListener { exception ->
                                                if (!isAdded) return@addOnFailureListener

                                                Toast.makeText(
                                                    requireContext(),
                                                    "Miktar artırılamadı: ${exception.message}",
                                                    Toast.LENGTH_LONG
                                                ).show()
                                            }
                                    }
                                    .setNegativeButton("İptal", null)
                                    .show()
                            }
                        }
                        .addOnFailureListener { exception ->
                            if (!isAdded) return@addOnFailureListener

                            Toast.makeText(
                                requireContext(),
                                "Barkod kontrolü yapılamadı: ${exception.message}",
                                Toast.LENGTH_LONG
                            ).show()
                        }
                }
            }

        }
    }
    private fun showDatePicker(onDateSelected: (Long) -> Unit) {

        val calendar = Calendar.getInstance()

        val year = calendar.get(Calendar.YEAR)
        val month = calendar.get(Calendar.MONTH)
        val day = calendar.get(Calendar.DAY_OF_MONTH)

        val datePickerDialog = DatePickerDialog(
            requireContext(),
            { _, selectedYear, selectedMonth, selectedDay ->

                val selectedCalendar = Calendar.getInstance()

                selectedCalendar.set(
                    selectedYear,
                    selectedMonth,
                    selectedDay,
                    0,
                    0,
                    0
                )

                selectedCalendar.set(Calendar.MILLISECOND, 0)

                onDateSelected(selectedCalendar.timeInMillis)
            },
            year,
            month,
            day
        )

        datePickerDialog.show()
    }

}