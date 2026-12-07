
package com.berra.shelflife.ui.products

import android.Manifest
import android.content.pm.PackageManager
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ExperimentalGetImage
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.navigation.fragment.findNavController
import com.berra.shelflife.R
import com.google.mlkit.vision.barcode.BarcodeScanning
import com.google.mlkit.vision.common.InputImage
import java.util.concurrent.Executors

@androidx.annotation.OptIn(
    markerClass = [ExperimentalGetImage::class]
)
class BarcodeScannerFragment : Fragment() {

    private lateinit var previewView: PreviewView

    private val barcodeScanner = BarcodeScanning.getClient()

    private val cameraExecutor =
        Executors.newSingleThreadExecutor()

    private var isBarcodeDetected = false

    private val cameraPermissionLauncher =
        registerForActivityResult(
            ActivityResultContracts.RequestPermission()
        ) { granted ->

            if (granted) {
                startCamera()
            } else {
                if (isAdded) {
                    Toast.makeText(
                        requireContext(),
                        "Barkod taramak için kamera izni gerekli",
                        Toast.LENGTH_SHORT
                    ).show()
                }
            }
        }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        return inflater.inflate(
            R.layout.fragment_barcode_scanner,
            container,
            false
        )
    }

    override fun onViewCreated(
        view: View,
        savedInstanceState: Bundle?
    ) {
        super.onViewCreated(view, savedInstanceState)

        previewView = view.findViewById(R.id.previewView)

        // Geri dönüş butonu artık MainActivity
        // üzerindeki Toolbar tarafından yönetiliyor.

        if (
            ContextCompat.checkSelfPermission(
                requireContext(),
                Manifest.permission.CAMERA
            ) == PackageManager.PERMISSION_GRANTED
        ) {
            startCamera()
        } else {
            cameraPermissionLauncher.launch(
                Manifest.permission.CAMERA
            )
        }
    }

    private fun startCamera() {

        val cameraProviderFuture =
            ProcessCameraProvider.getInstance(requireContext())

        cameraProviderFuture.addListener({

            if (!isAdded || view == null) {
                return@addListener
            }

            try {

                val cameraProvider =
                    cameraProviderFuture.get()

                val preview =
                    Preview.Builder().build()

                val imageAnalysis =
                    ImageAnalysis.Builder()
                        .setBackpressureStrategy(
                            ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST
                        )
                        .build()

                imageAnalysis.setAnalyzer(cameraExecutor) { imageProxy ->

                    val mediaImage = imageProxy.image

                    if (mediaImage == null || isBarcodeDetected) {
                        imageProxy.close()
                        return@setAnalyzer
                    }

                    val inputImage =
                        InputImage.fromMediaImage(
                            mediaImage,
                            imageProxy.imageInfo.rotationDegrees
                        )

                    barcodeScanner.process(inputImage)

                        .addOnSuccessListener { barcodes ->

                            val barcodeValue =
                                barcodes.firstOrNull {
                                    !it.rawValue.isNullOrBlank()
                                }?.rawValue

                            if (
                                barcodeValue != null &&
                                !isBarcodeDetected
                            ) {
                                isBarcodeDetected = true

                                activity?.runOnUiThread {

                                    if (isAdded && view != null) {

                                        Toast.makeText(
                                            requireContext(),
                                            "Barkod: $barcodeValue",
                                            Toast.LENGTH_LONG
                                        ).show()

                                        findNavController()
                                            .previousBackStackEntry
                                            ?.savedStateHandle
                                            ?.set(
                                                "scanned_barcode",
                                                barcodeValue
                                            )

                                        findNavController()
                                            .popBackStack()
                                    }
                                }
                            }
                        }

                        .addOnFailureListener { exception ->

                            android.util.Log.e(
                                "BarcodeScanner",
                                "Barkod analizi başarısız",
                                exception
                            )
                        }

                        .addOnCompleteListener {
                            imageProxy.close()
                        }
                }

                preview.surfaceProvider =
                    previewView.surfaceProvider

                val cameraSelector =
                    CameraSelector.DEFAULT_BACK_CAMERA

                cameraProvider.unbindAll()

                cameraProvider.bindToLifecycle(
                    viewLifecycleOwner,
                    cameraSelector,
                    preview,
                    imageAnalysis
                )

            } catch (exception: Exception) {

                if (isAdded) {
                    Toast.makeText(
                        requireContext(),
                        "Kamera başlatılamadı: ${exception.message}",
                        Toast.LENGTH_LONG
                    ).show()
                }
            }

        }, ContextCompat.getMainExecutor(requireContext()))
    }

    override fun onDestroyView() {
        super.onDestroyView()
        isBarcodeDetected = false
    }

    override fun onDestroy() {
        cameraExecutor.shutdown()
        barcodeScanner.close()
        super.onDestroy()
    }
}
