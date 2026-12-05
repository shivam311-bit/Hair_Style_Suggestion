package com.example.hairstylesuggestion

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.net.Uri
import android.os.Bundle
import android.util.Log
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageAnalysis
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import coil.compose.AsyncImage
import com.example.hairstylesuggestion.ui.theme.HairStyleSuggestionTheme
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.face.FaceDetection
import com.google.mlkit.vision.face.FaceDetectorOptions
import java.util.concurrent.Executors

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            val context = LocalContext.current
            val sessionManager = remember { SessionManager(context) }
            var isDarkMode by remember { mutableStateOf(sessionManager.isDarkMode()) }
            
            HairStyleSuggestionTheme(darkTheme = isDarkMode) {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    var isOnline by remember { mutableStateOf(isNetworkAvailable(context)) }
                    
                    if (isOnline) {
                        MainApp(
                            sessionManager = sessionManager,
                            isDarkMode = isDarkMode,
                            onDarkModeToggle = {
                                isDarkMode = it
                                sessionManager.setDarkMode(it)
                            }
                        )
                    } else {
                        NoInternetScreen(onRetry = {
                            isOnline = isNetworkAvailable(context)
                        })
                    }
                }
            }
        }
    }
}

fun isNetworkAvailable(context: Context): Boolean {
    val connectivityManager = context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager
    val network = connectivityManager.activeNetwork ?: return false
    val activeNetwork = connectivityManager.getNetworkCapabilities(network) ?: return false
    return when {
        activeNetwork.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) -> true
        activeNetwork.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) -> true
        activeNetwork.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) -> true
        else -> false
    }
}

@Composable
fun NoInternetScreen(onRetry: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(
            imageVector = Icons.Default.WifiOff,
            contentDescription = null,
            modifier = Modifier.size(100.dp),
            tint = MaterialTheme.colorScheme.primary
        )
        Spacer(Modifier.height(24.dp))
        Text("No Internet Connection", style = MaterialTheme.typography.headlineMedium)
        Spacer(Modifier.height(8.dp))
        Text("This app requires an active internet connection to function.", textAlign = androidx.compose.ui.text.style.TextAlign.Center)
        Spacer(Modifier.height(32.dp))
        Button(onClick = onRetry) {
            Text("Retry")
        }
    }
}

@Composable
fun MainApp(
    sessionManager: SessionManager,
    isDarkMode: Boolean,
    onDarkModeToggle: (Boolean) -> Unit
) {
    var isLoggedIn by remember { mutableStateOf(sessionManager.isLoggedIn()) }

    if (!isLoggedIn) {
        LoginRegistrationScreen(sessionManager = sessionManager, onLoginSuccess = { user ->
            sessionManager.saveUserSession(user)
            isLoggedIn = true
        })
    } else {
        HairStyleApp(
            sessionManager = sessionManager,
            isDarkMode = isDarkMode,
            onDarkModeToggle = onDarkModeToggle,
            onLogout = {
                sessionManager.logout()
                isLoggedIn = false
            }
        )
    }
}

@Composable
fun LoginRegistrationScreen(sessionManager: SessionManager, onLoginSuccess: (User) -> Unit) {
    var isLoginMode by remember { mutableStateOf(true) }
    var name by remember { mutableStateOf("") }
    var contact by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var ageRange by remember { mutableStateOf("18-25") }
    
    val context = LocalContext.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
            .verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        Text(
            text = if (isLoginMode) "Login" else "Register",
            style = MaterialTheme.typography.headlineLarge
        )
        Spacer(Modifier.height(32.dp))
        
        if (!isLoginMode) {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("Full Name / Username") },
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(16.dp))
        }

        OutlinedTextField(
            value = contact,
            onValueChange = { contact = it },
            label = { Text("Email or Mobile Number") },
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(16.dp))
        
        OutlinedTextField(
            value = password,
            onValueChange = { password = it },
            label = { Text("Password") },
            visualTransformation = PasswordVisualTransformation(),
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(16.dp))

        if (!isLoginMode) {
            Text("Select Age Range:", modifier = Modifier.align(Alignment.Start))
            val ages = listOf("Under 18", "18-25", "26-35", "36-50", "50+")
            var expanded by remember { mutableStateOf(false) }
            Box(modifier = Modifier.fillMaxWidth()) {
                OutlinedButton(onClick = { expanded = true }, modifier = Modifier.fillMaxWidth()) {
                    Text(ageRange)
                }
                DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                    ages.forEach { age ->
                        DropdownMenuItem(text = { Text(age) }, onClick = {
                            ageRange = age
                            expanded = false
                        })
                    }
                }
            }
            Spacer(Modifier.height(24.dp))
        }

        Button(
            onClick = {
                if (isLoginMode) {
                    val user = sessionManager.verifyLogin(contact, password)
                    if (user != null) {
                        onLoginSuccess(user)
                    } else {
                        Toast.makeText(context, "Invalid credentials or user not registered", Toast.LENGTH_LONG).show()
                    }
                } else {
                    if (name.isBlank() || contact.isBlank() || password.isBlank()) {
                        Toast.makeText(context, "Please fill all fields", Toast.LENGTH_SHORT).show()
                    } else if (password.length < 8) {
                        Toast.makeText(context, "Password must be at least 8 characters", Toast.LENGTH_SHORT).show()
                    } else {
                        sessionManager.registerUser(name, contact, password, ageRange)
                        Toast.makeText(context, "Registration successful! Please login.", Toast.LENGTH_SHORT).show()
                        isLoginMode = true
                    }
                }
            },
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(if (isLoginMode) "Login" else "Sign Up")
        }
        
        TextButton(onClick = { isLoginMode = !isLoginMode }) {
            Text(if (isLoginMode) "Need an account? Register" else "Have an account? Login")
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HairStyleApp(
    sessionManager: SessionManager,
    isDarkMode: Boolean,
    onDarkModeToggle: (Boolean) -> Unit,
    onLogout: () -> Unit
) {
    var gender by remember { mutableStateOf<Gender?>(null) }
    var faceShape by remember { mutableStateOf<FaceShape?>(null) }
    var showSourceSelection by remember { mutableStateOf(false) }
    var useCamera by remember { mutableStateOf(false) }
    var hasCameraPermission by remember { mutableStateOf(false) }
    var detectionError by remember { mutableStateOf<String?>(null) }
    
    var showInfoDialog by remember { mutableStateOf(false) }
    var infoTitle by remember { mutableStateOf("") }
    var infoContent by remember { mutableStateOf("") }

    val user = remember { sessionManager.getUserDetails() }
    val context = LocalContext.current
    
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        hasCameraPermission = isGranted
        if (isGranted) {
            useCamera = true
            detectionError = null
        }
    }

    val galleryLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        uri?.let {
            detectFaceFromUri(context, it) { shape ->
                if (shape != null) {
                    faceShape = shape
                    detectionError = null
                } else {
                    detectionError = "Face not recognized. Please provide a proper selfie."
                }
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Your Hair Stylist") },
                actions = {
                    var expanded by remember { mutableStateOf(false) }
                    IconButton(onClick = { expanded = true }) {
                        Icon(Icons.Default.MoreVert, contentDescription = "Menu")
                    }
                    DropdownMenu(
                        expanded = expanded,
                        onDismissRequest = { expanded = false }
                    ) {
                        DropdownMenuItem(
                            text = { 
                                Column {
                                    Text("Profile", fontWeight = FontWeight.Bold)
                                    Text("Name: ${user?.name ?: "User"}", style = MaterialTheme.typography.bodySmall)
                                    Text("Contact: ${user?.contact ?: ""}", style = MaterialTheme.typography.bodySmall)
                                    Text("Age: ${user?.ageRange ?: ""}", style = MaterialTheme.typography.bodySmall)
                                }
                            },
                            onClick = { expanded = false }
                        )
                        Divider()
                        DropdownMenuItem(
                            text = { 
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.Brightness4, contentDescription = null, modifier = Modifier.padding(end = 8.dp))
                                    Text("Dark Mode", modifier = Modifier.weight(1f))
                                    Switch(checked = isDarkMode, onCheckedChange = onDarkModeToggle)
                                }
                            },
                            onClick = { }
                        )
                        DropdownMenuItem(
                            text = { 
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.Info, contentDescription = null, modifier = Modifier.padding(end = 8.dp))
                                    Text("About App")
                                }
                            },
                            onClick = {
                                infoTitle = "About Hair Style Suggestion"
                                infoContent = "Hi, I’m Shivam, and I created this app to help people find the right hairstyle according to their face shape.\n\nChoosing a hairstyle can be confusing, and not every style suits every face. That’s why I built this app — to provide smart and practical hairstyle suggestions that match individual face shapes and enhance overall appearance.\n\nThis app analyzes basic face shape details and suggests hairstyles that are stylish, suitable, and easy to understand. The goal is to save time, avoid wrong choices, and help users feel more confident about their look.\n\nWhy I Made This App\n\n• To simplify hairstyle selection\n• To help users choose styles that suit their face shape\n• To combine technology with personal grooming\n• To create a useful and user-friendly experience\n\nI’m continuously working to improve the app by adding more hairstyle options, better suggestions, and smoother performance based on user feedback.\n\nThank you for using this app and trusting it for your style decisions ✨"
                                showInfoDialog = true
                                expanded = false
                            }
                        )
                        DropdownMenuItem(
                            text = { 
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.Security, contentDescription = null, modifier = Modifier.padding(end = 8.dp))
                                    Text("Privacy Policy")
                                }
                            },
                            onClick = {
                                infoTitle = "Privacy Policy"
                                infoContent = "Your face data is processed locally on your device and never uploaded to any server. We respect your privacy."
                                showInfoDialog = true
                                expanded = false
                            }
                        )
                        DropdownMenuItem(
                            text = { 
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.Description, contentDescription = null, modifier = Modifier.padding(end = 8.dp))
                                    Text("Terms & Conditions")
                                }
                            },
                            onClick = {
                                infoTitle = "Terms & Conditions"
                                infoContent = "This app is for educational purposes. Hairstyle suggestions are generated via algorithms based on generalized face shape patterns."
                                showInfoDialog = true
                                expanded = false
                            }
                        )
                        Divider()
                        DropdownMenuItem(
                            text = { 
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.Logout, contentDescription = null, modifier = Modifier.padding(end = 8.dp))
                                    Text("Logout")
                                }
                            },
                            onClick = {
                                onLogout()
                                expanded = false
                            }
                        )
                    }
                }
            )
        }
    ) { padding ->
        Box(modifier = Modifier.padding(padding)) {
            if (gender == null) {
                GenderSelectionScreen(onGenderSelected = { 
                    gender = it
                    showSourceSelection = true
                })
            } else if (faceShape == null) {
                if (showSourceSelection) {
                    ImageSourceSelectionScreen(
                        error = detectionError,
                        onCameraSelected = {
                            if (ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) {
                                useCamera = true
                                showSourceSelection = false
                                detectionError = null
                            } else {
                                permissionLauncher.launch(Manifest.permission.CAMERA)
                            }
                        },
                        onGallerySelected = {
                            galleryLauncher.launch("image/*")
                            detectionError = null
                        }
                    )
                } else if (useCamera) {
                    FaceDetectionScreen(
                        onFaceShapeDetected = { faceShape = it },
                        onNoFaceDetected = {
                            detectionError = "Face not recognized. Please try again."
                            useCamera = false
                            showSourceSelection = true
                        }
                    )
                } else {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        CircularProgressIndicator()
                    }
                }
            } else {
                SuggestionsScreenContent(
                    gender = gender!!,
                    faceShape = faceShape!!,
                    onReset = {
                        gender = null
                        faceShape = null
                        showSourceSelection = false
                        useCamera = false
                        detectionError = null
                    }
                )
            }
        }
    }

    if (showInfoDialog) {
        AlertDialog(
            onDismissRequest = { showInfoDialog = false },
            title = { Text(infoTitle) },
            text = { 
                Box(modifier = Modifier.heightIn(max = 400.dp).verticalScroll(rememberScrollState())) {
                    Text(infoContent) 
                }
            },
            confirmButton = {
                TextButton(onClick = { showInfoDialog = false }) {
                    Text("OK")
                }
            }
        )
    }
}

@Composable
fun ImageSourceSelectionScreen(error: String?, onCameraSelected: () -> Unit, onGallerySelected: () -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize().padding(16.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text("Provide Your Face Photo", style = MaterialTheme.typography.headlineMedium)
        
        error?.let {
            Spacer(modifier = Modifier.height(16.dp))
            Text(it, color = MaterialTheme.colorScheme.error, textAlign = androidx.compose.ui.text.style.TextAlign.Center)
        }

        Spacer(modifier = Modifier.height(32.dp))
        Button(
            onClick = onCameraSelected,
            modifier = Modifier.fillMaxWidth(0.7f)
        ) {
            Icon(Icons.Default.CameraAlt, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text("Take a Selfie")
        }
        Spacer(modifier = Modifier.height(16.dp))
        OutlinedButton(
            onClick = onGallerySelected,
            modifier = Modifier.fillMaxWidth(0.7f)
        ) {
            Icon(Icons.Default.PhotoLibrary, contentDescription = null)
            Spacer(Modifier.width(8.dp))
            Text("Upload from Gallery")
        }
    }
}

fun detectFaceFromUri(context: Context, uri: Uri, onDetected: (FaceShape?) -> Unit) {
    val image: InputImage
    try {
        image = InputImage.fromFilePath(context, uri)
        val options = FaceDetectorOptions.Builder()
            .setLandmarkMode(FaceDetectorOptions.LANDMARK_MODE_ALL)
            .setPerformanceMode(FaceDetectorOptions.PERFORMANCE_MODE_ACCURATE)
            .build()
        val detector = FaceDetection.getClient(options)
        detector.process(image)
            .addOnSuccessListener { faces ->
                if (faces.isNotEmpty()) {
                    val face = faces[0]
                    val bounds = face.boundingBox
                    val ratio = bounds.height().toFloat() / bounds.width().toFloat()
                    val shape = when {
                        ratio > 1.5f -> FaceShape.OBLONG
                        ratio < 1.1f -> FaceShape.ROUND
                        ratio > 1.2f && ratio < 1.4f -> FaceShape.OVAL
                        else -> FaceShape.HEART
                    }
                    onDetected(shape)
                } else {
                    onDetected(null)
                }
            }
            .addOnFailureListener {
                onDetected(null)
            }
    } catch (e: Exception) {
        e.printStackTrace()
        onDetected(null)
    }
}

@Composable
fun GenderSelectionScreen(onGenderSelected: (Gender) -> Unit) {
    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text("Select Your Gender", style = MaterialTheme.typography.headlineMedium)
        Spacer(modifier = Modifier.height(32.dp))
        Row {
            Button(onClick = { onGenderSelected(Gender.MALE) }) {
                Icon(Icons.Default.Male, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Male")
            }
            Spacer(modifier = Modifier.width(16.dp))
            Button(onClick = { onGenderSelected(Gender.FEMALE) }) {
                Icon(Icons.Default.Female, contentDescription = null)
                Spacer(Modifier.width(8.dp))
                Text("Female")
            }
        }
    }
}

@Composable
fun FaceDetectionScreen(onFaceShapeDetected: (FaceShape) -> Unit, onNoFaceDetected: () -> Unit) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val cameraProviderFuture = remember { ProcessCameraProvider.getInstance(context) }
    var lensFacing by remember { mutableStateOf(CameraSelector.LENS_FACING_FRONT) }
    var detectedShape by remember { mutableStateOf<FaceShape?>(null) }

    Box(modifier = Modifier.fillMaxSize()) {
        key(lensFacing) {
            AndroidView(
                factory = { ctx ->
                    val previewView = PreviewView(ctx)
                    val executor = Executors.newSingleThreadExecutor()
                    cameraProviderFuture.addListener({
                        val cameraProvider = cameraProviderFuture.get()
                        cameraProvider.unbindAll()
                        
                        val preview = Preview.Builder().build().also {
                            it.setSurfaceProvider(previewView.surfaceProvider)
                        }

                        val analyzer = ImageAnalysis.Builder()
                            .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                            .build()
                            .also {
                                it.setAnalyzer(executor, FaceAnalyzer { shape ->
                                    detectedShape = shape
                                })
                            }

                        val cameraSelector = CameraSelector.Builder()
                            .requireLensFacing(lensFacing)
                            .build()

                        try {
                            cameraProvider.bindToLifecycle(
                                lifecycleOwner,
                                cameraSelector,
                                preview,
                                analyzer
                            )
                        } catch (e: Exception) {
                            Log.e("Camera", "Use case binding failed", e)
                        }
                    }, ContextCompat.getMainExecutor(context))
                    previewView
                },
                modifier = Modifier.fillMaxSize()
            )
        }

        Row(
            modifier = Modifier.fillMaxWidth().padding(16.dp),
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            IconButton(
                onClick = onNoFaceDetected,
                modifier = Modifier.background(Color.Black.copy(alpha = 0.5f), CircleShape)
            ) {
                Icon(Icons.Default.ArrowBack, contentDescription = "Back", tint = Color.White)
            }

            IconButton(
                onClick = {
                    lensFacing = if (lensFacing == CameraSelector.LENS_FACING_FRONT) {
                        CameraSelector.LENS_FACING_BACK
                    } else {
                        CameraSelector.LENS_FACING_FRONT
                    }
                },
                modifier = Modifier.background(Color.Black.copy(alpha = 0.5f), CircleShape)
            ) {
                Icon(Icons.Default.FlipCameraAndroid, contentDescription = "Switch Camera", tint = Color.White)
            }
        }

        Column(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(32.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            detectedShape?.let {
                Text(
                    "Detected Shape: $it",
                    color = Color.White,
                    style = MaterialTheme.typography.headlineSmall,
                    modifier = Modifier.background(Color.Black.copy(alpha = 0.5f), RoundedCornerShape(8.dp)).padding(8.dp)
                )
                Spacer(Modifier.height(16.dp))
                Button(onClick = { onFaceShapeDetected(it) }) {
                    Text("Submit Photo")
                }
            } ?: Text(
                "Position your face in the frame...",
                color = Color.White,
                modifier = Modifier.background(Color.Black.copy(alpha = 0.5f), RoundedCornerShape(8.dp)).padding(8.dp)
            )
        }
    }
}

@Composable
fun SuggestionsScreenContent(
    gender: Gender,
    faceShape: FaceShape,
    onReset: () -> Unit
) {
    val bestStyle = remember(gender, faceShape) {
        HairStyleRepository.getBestSuggestion(gender, faceShape)
    }
    val colorSuggestions = remember { HairStyleRepository.getColorSuggestions() }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
    ) {
        if (bestStyle != null) {
            Text(
                "The perfect style for your $faceShape face:",
                style = MaterialTheme.typography.titleMedium,
                modifier = Modifier.padding(16.dp)
            )

            Card(
                modifier = Modifier
                    .padding(horizontal = 16.dp)
                    .fillMaxWidth(),
                shape = RoundedCornerShape(16.dp)
            ) {
                Column {
                    AsyncImage(
                        model = bestStyle.imageUrl,
                        contentDescription = bestStyle.name,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(400.dp),
                        contentScale = ContentScale.Crop
                    )
                    Text(
                        text = bestStyle.name,
                        modifier = Modifier.padding(16.dp),
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        Spacer(Modifier.height(24.dp))
        Divider(Modifier.padding(horizontal = 16.dp))
        
        Text(
            "Recommended Hair Colors",
            style = MaterialTheme.typography.titleLarge,
            modifier = Modifier.padding(16.dp),
            fontWeight = FontWeight.Bold
        )

        LazyRow(
            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(20.dp)
        ) {
            items(colorSuggestions) { color ->
                ColorCard(color)
            }
        }
        
        Spacer(Modifier.height(16.dp))
        Button(
            onClick = onReset,
            modifier = Modifier.align(Alignment.CenterHorizontally).padding(16.dp)
        ) {
            Text("Try Another Style")
        }
        Spacer(Modifier.height(32.dp))
    }
}

@Composable
fun ColorCard(color: HairColor) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.width(120.dp)
    ) {
        Box(
            modifier = Modifier
                .size(80.dp)
                .clip(CircleShape)
                .background(Color(android.graphics.Color.parseColor(color.hexCode)))
        )
        Text(
            text = color.name,
            style = MaterialTheme.typography.titleSmall,
            modifier = Modifier.padding(top = 8.dp),
            fontWeight = FontWeight.Medium
        )
        Text(
            text = color.description,
            style = MaterialTheme.typography.labelSmall,
            modifier = Modifier.padding(top = 2.dp),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 2,
            textAlign = androidx.compose.ui.text.style.TextAlign.Center
        )
    }
}
