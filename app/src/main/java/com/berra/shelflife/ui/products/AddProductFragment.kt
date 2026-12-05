
package com.berra.shelflife.ui.products

import android.app.DatePickerDialog
import android.net.Uri
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ArrayAdapter
import android.widget.Button
import android.widget.EditText
import android.widget.ImageView
import android.widget.Spinner
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AlertDialog
import androidx.fragment.app.Fragment
import androidx.lifecycle.lifecycleScope
import androidx.navigation.fragment.findNavController
import coil.load
import com.berra.shelflife.R
import com.berra.shelflife.model.Product
import com.berra.shelflife.model.ProductCategory
import com.berra.shelflife.model.ProductLocation
import com.berra.shelflife.network.SupabaseImageService
import com.berra.shelflife.repository.HouseholdRepository
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.CollectionReference
import com.google.firebase.firestore.DocumentReference
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch
import kotlinx.coroutines.tasks.await
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale

class AddProductFragment : Fragment() {

    private val householdRepository = HouseholdRepository()

    private var activeProductsCollection: CollectionReference? = null
    private var editingProductId: String? = null

    private var purchaseDate: Long? = null
    private var expiryDate: Long? = null
    private var openedDate: Long? = null

    private var selectedImageUri: Uri? = null
    private var existingImagePath: String? = null

    private lateinit var imagePreview: ImageView
    private lateinit var saveButton: Button

    private lateinit var auth: FirebaseAuth
    private lateinit var firestore: FirebaseFirestore

    private var isSaving = false

    private val photoPicker = registerForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri != null) {
            selectedImageUri = uri

            if (this::imagePreview.isInitialized) {
                imagePreview.setImageURI(uri)
                imagePreview.visibility = View.VISIBLE
            }
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        return inflater.inflate(
            R.layout.fragment_add_product,
            container,
            false
        )
    }

    override fun onViewCreated(
        view: View,
        savedInstanceState: Bundle?
    ) {
        super.onViewCreated(view, savedInstanceState)

        editingProductId = arguments?.getString("productId")

        auth = FirebaseAuth.getInstance()
        firestore = FirebaseFirestore.getInstance()

        saveButton = view.findViewById(R.id.buttonSave)
        saveButton.isEnabled = false

        resolveProductsCollection(
            onSuccess = { collection ->
                if (isAdded && this.view != null) {
                    activeProductsCollection = collection
                    saveButton.isEnabled = true
                }
            },
            onError = { message ->
                if (isAdded && this.view != null) {
                    showMessage(
                        "Ürün koleksiyonu belirlenemedi: $message"
                    )
                }
            }
        )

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

        val quantityEditText =
            view.findViewById<EditText>(R.id.editTextQuantity)

        val notesEditText =
            view.findViewById<EditText>(R.id.editTextNotes)

        val scanBarcodeButton =
            view.findViewById<Button>(R.id.buttonScanBarcode)

        val selectPhotoButton =
            view.findViewById<Button>(R.id.buttonSelectPhoto)

        imagePreview =
            view.findViewById(R.id.imageViewProductPreview)

        selectPhotoButton.setOnClickListener {
            photoPicker.launch("image/*")
        }

        findNavController().currentBackStackEntry
            ?.savedStateHandle
            ?.getLiveData<String>("scanned_barcode")
            ?.observe(viewLifecycleOwner) { barcode ->
                barcodeEditText.setText(barcode)
            }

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

            resolveProductsCollection(
                onSuccess = { productsCollection ->
                    productsCollection
                        .document(idToEdit)
                        .get()
                        .addOnSuccessListener { document ->

                            if (!isAdded) {
                                return@addOnSuccessListener
                            }

                            val product =
                                document.toObject(Product::class.java)

                            if (product != null) {

                                productNameEditText.setText(
                                    product.name
                                )

                                barcodeEditText.setText(
                                    product.barcode ?: ""
                                )

                                quantityEditText.setText(
                                    product.quantity.toString()
                                )

                                notesEditText.setText(
                                    product.notes
                                )

                                existingImagePath = product.imagePath

                                val savedImagePath = existingImagePath
                                    ?.takeIf { it.isNotBlank() }

                                if (savedImagePath != null) {

                                    viewLifecycleOwner.lifecycleScope.launch {
                                        try {
                                            val imageUrl =
                                                SupabaseImageService.getImageUrl(
                                                    savedImagePath
                                                )

                                            if (selectedImageUri == null) {
                                                imagePreview.visibility =
                                                    View.VISIBLE

                                                imagePreview.load(imageUrl) {
                                                    crossfade(true)
                                                }
                                            }

                                        } catch (exception: Exception) {
                                            android.util.Log.e(
                                                "AddProductFragment",
                                                "Mevcut ürün fotoğrafı gösterilemedi",
                                                exception
                                            )
                                        }
                                    }
                                }

                                categorySpinner.setSelection(
                                    ProductCategory.entries
                                        .indexOf(product.category)
                                        .coerceAtLeast(0)
                                )

                                locationSpinner.setSelection(
                                    ProductLocation.entries
                                        .indexOf(product.location)
                                        .coerceAtLeast(0)
                                )

                                purchaseDate = product.purchaseDate
                                expiryDate = product.expiryDate
                                openedDate = product.openedDate

                                purchaseDateButton.text =
                                    formatDate(purchaseDate)
                                        ?: "Satın Alma Tarihi Seç"

                                expiryDateButton.text =
                                    formatDate(expiryDate)
                                        ?: "Son Kullanma Tarihi Seç"

                                openedDateButton.text =
                                    formatDate(openedDate)
                                        ?: "Açılma Tarihi Seç (İsteğe Bağlı)"
                            }
                        }
                        .addOnFailureListener { exception ->

                            if (!isAdded) {
                                return@addOnFailureListener
                            }

                            showMessage(
                                "Ürün bilgileri yüklenemedi: ${exception.message}"
                            )
                        }
                },
                onError = { message ->
                    if (isAdded) {
                        showMessage(
                            "Ürün koleksiyonu belirlenemedi: $message"
                        )
                    }
                }
            )
        }

        scanBarcodeButton.setOnClickListener {
            findNavController().navigate(
                R.id.action_addProductFragment_to_barcodeScannerFragment
            )
        }

        purchaseDateButton.setOnClickListener {
            showDatePicker { selectedDate ->
                purchaseDate = selectedDate

                purchaseDateButton.text =
                    formatDate(selectedDate)
                        ?: "Satın Alma Tarihi Seç"
            }
        }

        expiryDateButton.setOnClickListener {
            showDatePicker { selectedDate ->
                expiryDate = selectedDate

                expiryDateButton.text =
                    formatDate(selectedDate)
                        ?: "Son Kullanma Tarihi Seç"
            }
        }

        openedDateButton.setOnClickListener {
            showDatePicker { selectedDate ->
                openedDate = selectedDate

                openedDateButton.text =
                    formatDate(selectedDate)
                        ?: "Açılma Tarihi Seç (İsteğe Bağlı)"
            }
        }

        saveButton.setOnClickListener {

            if (isSaving) {
                return@setOnClickListener
            }

            val productName =
                productNameEditText.text.toString().trim()

            if (productName.isEmpty()) {
                productNameEditText.error =
                    "Ürün adı boş bırakılamaz"
                return@setOnClickListener
            }

            val selectedExpiryDate = expiryDate

            if (selectedExpiryDate == null) {
                showMessage(
                    "Son kullanma tarihi seçmelisiniz"
                )
                return@setOnClickListener
            }

            val currentUser = auth.currentUser

            if (currentUser == null) {
                showMessage(
                    "Kullanıcı oturumu bulunamadı"
                )
                return@setOnClickListener
            }

            val currentUid = currentUser.uid

            val quantity =
                quantityEditText.text.toString()
                    .toDoubleOrNull() ?: 0.0

            val notes =
                notesEditText.text.toString().trim()

            val selectedCategory =
                categorySpinner.selectedItem as ProductCategory

            val selectedLocation =
                locationSpinner.selectedItem as ProductLocation

            val barcode =
                barcodeEditText.text.toString()
                    .trim()
                    .ifEmpty { null }

            val productsCollection = activeProductsCollection

            if (productsCollection == null) {
                showMessage(
                    "Ürün koleksiyonu henüz hazır değil."
                )
                return@setOnClickListener
            }

            val productDocument =
                editingProductId?.let { id ->
                    productsCollection.document(id)
                } ?: productsCollection.document()

            val selectedPhoto = selectedImageUri

            if (editingProductId != null) {

                val updates = mapOf(
                    "name" to productName,
                    "category" to selectedCategory,
                    "location" to selectedLocation,
                    "quantity" to quantity,
                    "purchaseDate" to purchaseDate,
                    "expiryDate" to selectedExpiryDate,
                    "openedDate" to openedDate,
                    "notes" to notes,
                    "barcode" to barcode
                )

                isSaving = true
                saveButton.isEnabled = false

                viewLifecycleOwner.lifecycleScope.launch {
                    try {
                        productDocument.update(updates).await()

                        uploadPhotoIfSelected(
                            productDocument,
                            selectedPhoto
                        )

                        showMessage(
                            "Ürün başarıyla güncellendi"
                        )

                        findNavController().popBackStack()

                    } catch (exception: Exception) {
                        showMessage(
                            "İşlem tamamlanamadı: ${exception.message}"
                        )
                    } finally {
                        isSaving = false
                        saveButton.isEnabled = true
                    }
                }

            } else {

                val product = Product(
                    id = productDocument.id,
                    userId = currentUid,
                    name = productName,
                    category = selectedCategory,
                    location = selectedLocation,
                    quantity = quantity,
                    purchaseDate = purchaseDate,
                    expiryDate = selectedExpiryDate,
                    openedDate = openedDate,
                    notes = notes,
                    barcode = barcode,
                    createdAt = System.currentTimeMillis()
                )

                fun saveNewProduct() {

                    isSaving = true
                    saveButton.isEnabled = false

                    viewLifecycleOwner.lifecycleScope.launch {
                        try {
                            productDocument.set(product).await()

                            uploadPhotoIfSelected(
                                productDocument,
                                selectedPhoto
                            )

                            showMessage(
                                "Ürün başarıyla kaydedildi"
                            )

                            findNavController().popBackStack()

                        } catch (exception: Exception) {

                            showMessage(
                                "İşlem tamamlanamadı: ${exception.message}"
                            )

                        } finally {
                            isSaving = false
                            saveButton.isEnabled = true
                        }
                    }
                }

                if (barcode.isNullOrBlank()) {

                    saveNewProduct()

                } else {

                    isSaving = true
                    saveButton.isEnabled = false

                    productsCollection
                        .whereEqualTo("barcode", barcode)
                        .get()
                        .addOnSuccessListener { documents ->

                            isSaving = false
                            saveButton.isEnabled = true

                            if (!isAdded) {
                                return@addOnSuccessListener
                            }

                            if (documents.isEmpty) {

                                saveNewProduct()

                            } else {

                                val existingDocument =
                                    documents.documents.first()

                                AlertDialog.Builder(
                                    requireContext()
                                )
                                    .setTitle(
                                        "Ürün zaten kayıtlı"
                                    )
                                    .setMessage(
                                        "Bu ürün zaten kayıtlı. Miktarı artırmak ister misiniz?"
                                    )
                                    .setPositiveButton(
                                        "Miktarı Artır"
                                    ) { _, _ ->

                                        isSaving = true
                                        saveButton.isEnabled = false

                                        viewLifecycleOwner.lifecycleScope.launch {
                                            try {
                                                existingDocument.reference
                                                    .update(
                                                        "quantity",
                                                        FieldValue.increment(
                                                            product.quantity
                                                        )
                                                    )
                                                    .await()

                                                showMessage(
                                                    "Miktar artırıldı"
                                                )

                                                findNavController()
                                                    .popBackStack()

                                            } catch (exception: Exception) {

                                                showMessage(
                                                    "Miktar artırılamadı: ${exception.message}"
                                                )

                                            } finally {
                                                isSaving = false
                                                saveButton.isEnabled = true
                                            }
                                        }
                                    }
                                    .setNegativeButton(
                                        "İptal",
                                        null
                                    )
                                    .show()
                            }
                        }
                        .addOnFailureListener { exception ->

                            isSaving = false
                            saveButton.isEnabled = true

                            if (!isAdded) {
                                return@addOnFailureListener
                            }

                            showMessage(
                                "Barkod kontrolü yapılamadı: ${exception.message}"
                            )
                        }
                }
            }
        }
    }

    private suspend fun uploadPhotoIfSelected(
        productDocument: DocumentReference,
        photoUri: Uri?
    ) {
        if (photoUri == null) return

        val appContext = requireContext().applicationContext

        // Ürün ortak evdeyse ev kimliğini belirle.
        // Kişisel üründe householdId null kalır.
        val householdId =
            productDocument.parent.parent
                ?.takeIf {
                    it.parent.id == "households"
                }
                ?.id

        val newImagePath =
            SupabaseImageService.uploadImage(
                context = appContext,
                productId = productDocument.id,
                imageUri = photoUri,
                householdId = householdId
            )

        try {
            productDocument.update(
                "imagePath",
                newImagePath
            ).await()

        } catch (exception: Exception) {

            try {
                SupabaseImageService.deleteImage(
                    newImagePath
                )
            } catch (_: Exception) {
                // Asıl hatayı koru.
            }

            throw exception
        }

        val oldPath = existingImagePath

        if (
            !oldPath.isNullOrBlank() &&
            oldPath != newImagePath
        ) {
            try {
                SupabaseImageService.deleteImage(
                    oldPath
                )
            } catch (_: Exception) {
                // Eski fotoğraf silinemese de
                // yeni kayıt geçerli kalır.
            }
        }

        existingImagePath = newImagePath
        selectedImageUri = null
    }

    private fun resolveProductsCollection(
        onSuccess: (CollectionReference) -> Unit,
        onError: (String) -> Unit
    ) {
        val uid = auth.currentUser?.uid

        if (uid == null) {
            onError(
                "Kullanıcı oturumu bulunamadı."
            )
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

    private fun showMessage(message: String) {
        if (!isAdded) return

        Toast.makeText(
            requireContext(),
            message,
            Toast.LENGTH_LONG
        ).show()
    }

    private fun formatDate(date: Long?): String? {
        if (date == null) return null

        return SimpleDateFormat(
            "dd/MM/yyyy",
            Locale.getDefault()
        ).format(Date(date))
    }

    private fun showDatePicker(
        onDateSelected: (Long) -> Unit
    ) {
        val calendar = Calendar.getInstance()

        val datePickerDialog = DatePickerDialog(
            requireContext(),
            { _, year, month, day ->

                val selectedCalendar =
                    Calendar.getInstance()

                selectedCalendar.set(
                    year,
                    month,
                    day,
                    0,
                    0,
                    0
                )

                selectedCalendar.set(
                    Calendar.MILLISECOND,
                    0
                )

                onDateSelected(
                    selectedCalendar.timeInMillis
                )
            },
            calendar.get(Calendar.YEAR),
            calendar.get(Calendar.MONTH),
            calendar.get(Calendar.DAY_OF_MONTH)
        )

        datePickerDialog.show()
    }
}
