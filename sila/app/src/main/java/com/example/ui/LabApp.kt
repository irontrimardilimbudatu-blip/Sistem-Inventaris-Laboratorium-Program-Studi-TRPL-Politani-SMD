package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.AssignmentReturn
import androidx.compose.material.icons.filled.Assessment
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.Dashboard
import androidx.compose.material.icons.filled.FactCheck
import androidx.compose.material.icons.filled.History
import androidx.compose.material.icons.filled.Science
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import com.example.R
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.auth.CampusSessionStore
import com.example.auth.GoogleAuthHelper
import com.example.data.local.LabDatabase
import com.example.data.model.ItemCategory
import com.example.data.model.LabItemEntity
import com.example.data.model.UserEntity
import com.example.data.remote.LaragonConfigStore
import com.example.data.repository.LabRepository
import com.example.ui.screens.BorrowingScreen
import com.example.ui.screens.CatalogScreen
import com.example.ui.screens.DashboardDestination
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.HistoryScreen
import com.example.ui.screens.LoanRequestDialog
import com.example.ui.screens.LoginScreen
import com.example.ui.screens.ReportScreen
import com.example.ui.screens.ReturnScreen
import com.example.ui.screens.RoleOnboardingScreen
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.FirebaseUser
import com.google.firebase.auth.auth
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.callbackFlow

private const val ROUTE_DASHBOARD = "dashboard"

private fun FirebaseAuth.authStateFlow() = callbackFlow<FirebaseUser?> {
    val listener = FirebaseAuth.AuthStateListener { auth ->
        trySend(auth.currentUser)
    }
    addAuthStateListener(listener)
    trySend(currentUser)
    awaitClose { removeAuthStateListener(listener) }
}

@Composable
fun LabTrplApp() {
    val context = LocalContext.current
    LaunchedEffect(context) {
        CampusSessionStore.init(context)
    }

    val authFlow = remember { Firebase.auth.authStateFlow() }
    val firebaseUser by authFlow.collectAsStateWithLifecycle(initialValue = Firebase.auth.currentUser)
    val campusUid by CampusSessionStore.activeCampusUid.collectAsStateWithLifecycle()

    val activeGoogleUser = firebaseUser
    val activeCampusUid = campusUid

    when {
        activeGoogleUser != null -> {
            key("google_${activeGoogleUser.uid}") {
                AuthenticatedLabSession(
                    sessionKey = activeGoogleUser.uid,
                    firebaseUser = activeGoogleUser,
                    campusUid = null
                )
            }
        }
        activeCampusUid != null -> {
            key("campus_$activeCampusUid") {
                AuthenticatedLabSession(
                    sessionKey = activeCampusUid,
                    firebaseUser = null,
                    campusUid = activeCampusUid
                )
            }
        }
        else -> {
            LoginScreen(
                onCampusLogin = { campus, username, password ->
                    val repo = LabRepository(
                        LabDatabase.getInstance(context.applicationContext),
                        LaragonConfigStore.getBaseUrl(context.applicationContext)
                    )
                    repo.loginWithCampus(campus, username, password)
                },
                onCampusRegister = { campus, fullName, identityNumber, email, role, username, password ->
                    val repo = LabRepository(
                        LabDatabase.getInstance(context.applicationContext),
                        LaragonConfigStore.getBaseUrl(context.applicationContext)
                    )
                    repo.registerCampusAccount(campus, fullName, identityNumber, email, role, username, password)
                },
                onGoogleAuthSuccess = { /* AuthStateListener drives navigation */ }
            )
        }
    }
}

@Composable
private fun AuthenticatedLabSession(
    sessionKey: String,
    firebaseUser: FirebaseUser?,
    campusUid: String?
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    val viewModel: LabViewModel = viewModel(
        key = sessionKey,
        factory = viewModelFactory {
            initializer {
                if (firebaseUser != null) {
                    LabViewModel.createForGoogle(context.applicationContext, firebaseUser)
                } else {
                    LabViewModel.createForCampus(context.applicationContext, campusUid ?: sessionKey)
                }
            }
        }
    )

    val profileState by viewModel.profileState.collectAsStateWithLifecycle()

    fun signOut() {
        CampusSessionStore.clearSession(context)
        if (firebaseUser != null) {
            GoogleAuthHelper.signOut(
                credentialManager = credentialManager,
                scope = scope
            )
        }
    }

    when (val state = profileState) {
        is ProfileUiState.Loading -> {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                CircularProgressIndicator()
            }
        }

        is ProfileUiState.Ready -> {
            val user = state.user
            if (user == null) {
                RoleOnboardingScreen(
                    googleDisplayName = viewModel.googleDisplayName,
                    googleEmail = viewModel.googleEmail,
                    googlePhotoUrl = viewModel.googlePhotoUrl,
                    onSaveProfile = viewModel::saveUserRoleProfile,
                    onSignOut = ::signOut
                )
            } else {
                LabMainScaffold(
                    user = user,
                    viewModel = viewModel,
                    onLogout = ::signOut
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun LabMainScaffold(
    user: UserEntity,
    viewModel: LabViewModel,
    onLogout: () -> Unit
) {
    val context = LocalContext.current
    val items by viewModel.allItems.collectAsStateWithLifecycle()
    val transactions by viewModel.allTransactions.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    var loanDialogItem by remember { mutableStateOf<LabItemEntity?>(null) }
    var showLoanDialog by remember { mutableStateOf(false) }
    var isSubmittingLoan by remember { mutableStateOf(false) }
    var loanSubmitError by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        viewModel.snackbarEvents.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    val navController = rememberNavController()
    val navBackStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = navBackStackEntry?.destination?.route ?: ROUTE_DASHBOARD

    val topDestinations = listOf(
        Triple(ROUTE_DASHBOARD, "Beranda", Icons.Filled.Dashboard),
        Triple(DashboardDestination.DATA_ALAT.route, "Alat", Icons.Filled.Build),
        Triple(DashboardDestination.PEMINJAMAN.route, "Pinjam", Icons.Filled.FactCheck),
        Triple(DashboardDestination.PENGEMBALIAN.route, "Kembali", Icons.AutoMirrored.Filled.AssignmentReturn),
        Triple(DashboardDestination.LAPORAN.route, "Laporan", Icons.Filled.Assessment)
    )

    fun navigateTop(route: String) {
        navController.navigate(route) {
            popUpTo(ROUTE_DASHBOARD) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    if (currentRoute != ROUTE_DASHBOARD) {
        BackHandler {
            navController.popBackStack(ROUTE_DASHBOARD, inclusive = false)
        }
    }

    val screenTitle = when (currentRoute) {
        DashboardDestination.DATA_ALAT.route -> "Data Alat Laboratorium"
        DashboardDestination.DATA_BAHAN.route -> "Data Bahan Praktek"
        DashboardDestination.PEMINJAMAN.route -> "Peminjaman & Verifikasi"
        DashboardDestination.PENGEMBALIAN.route -> "Pengembalian Alat"
        DashboardDestination.RIWAYAT.route -> "Riwayat Transaksi"
        DashboardDestination.LAPORAN.route -> "Laporan & Cetak"
        else -> "SILA • TRPL Politani"
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            topBar = {
                TopAppBar(
                    title = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (currentRoute == ROUTE_DASHBOARD) {
                                androidx.compose.material3.Surface(
                                    shape = CircleShape,
                                    color = Color(0xFFF3F6FA),
                                    modifier = Modifier.size(30.dp)
                                ) {
                                    Image(
                                        painter = painterResource(id = R.drawable.logo_politani),
                                        contentDescription = "Logo Politani",
                                        contentScale = ContentScale.Fit,
                                        modifier = Modifier.padding(2.dp)
                                    )
                                }
                                androidx.compose.material3.Surface(
                                    shape = RoundedCornerShape(7.dp),
                                    color = Color(0xFFF3F6FA),
                                    modifier = Modifier.size(30.dp)
                                ) {
                                    Image(
                                        painter = painterResource(id = R.drawable.logo_trpl),
                                        contentDescription = "Logo TRPL",
                                        contentScale = ContentScale.Fit,
                                        modifier = Modifier.padding(2.dp)
                                    )
                                }
                            }
                            Text(screenTitle, style = MaterialTheme.typography.titleLarge)
                        }
                    },
                    navigationIcon = {
                        if (currentRoute != ROUTE_DASHBOARD) {
                            IconButton(
                                onClick = { navController.popBackStack(ROUTE_DASHBOARD, inclusive = false) }
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                    contentDescription = "Kembali ke Dashboard"
                                )
                            }
                        }
                    },
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.surface,
                        titleContentColor = MaterialTheme.colorScheme.onSurface
                    )
                )
            },
            bottomBar = {
                if (!useRail) {
                    NavigationBar {
                        topDestinations.forEach { (route, label, icon) ->
                            val selected = currentRoute == route ||
                                (route == DashboardDestination.DATA_ALAT.route && currentRoute == DashboardDestination.DATA_BAHAN.route)
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateTop(route) },
                                icon = { Icon(icon, contentDescription = label) },
                                label = { Text(label) }
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useRail) {
                    NavigationRail {
                        topDestinations.forEach { (route, label, icon) ->
                            NavigationRailItem(
                                selected = currentRoute == route,
                                onClick = { navigateTop(route) },
                                icon = { Icon(icon, contentDescription = label) },
                                label = { Text(label) }
                            )
                        }
                        NavigationRailItem(
                            selected = currentRoute == DashboardDestination.DATA_BAHAN.route,
                            onClick = { navigateTop(DashboardDestination.DATA_BAHAN.route) },
                            icon = { Icon(Icons.Filled.Science, contentDescription = "Bahan") },
                            label = { Text("Bahan") }
                        )
                        NavigationRailItem(
                            selected = currentRoute == DashboardDestination.RIWAYAT.route,
                            onClick = { navigateTop(DashboardDestination.RIWAYAT.route) },
                            icon = { Icon(Icons.Filled.History, contentDescription = "Riwayat") },
                            label = { Text("Riwayat") }
                        )
                    }
                }

                BoxWithConstraints(
                    modifier = Modifier.weight(1f),
                    contentAlignment = Alignment.TopCenter
                ) {
                    NavHost(
                        navController = navController,
                        startDestination = ROUTE_DASHBOARD,
                        modifier = Modifier
                            .fillMaxSize()
                            .widthIn(max = 840.dp)
                    ) {
                        composable(ROUTE_DASHBOARD) {
                            DashboardScreen(
                                currentUser = user,
                                items = items,
                                transactions = transactions,
                                onNavigate = { dest -> navigateTop(dest.route) },
                                onOpenNewLoan = {
                                    loanDialogItem = null
                                    showLoanDialog = true
                                },
                                onUpdateRoleProfile = viewModel::saveUserRoleProfile,
                                onLogout = onLogout
                            )
                        }

                        composable(DashboardDestination.DATA_ALAT.route) {
                            CatalogScreen(
                                currentUser = user,
                                items = items,
                                fixedCategory = ItemCategory.ALAT,
                                onRequestLoanForItem = { item ->
                                    loanDialogItem = item
                                    showLoanDialog = true
                                },
                                onSaveItem = viewModel::saveItem,
                                onDeleteItem = viewModel::deleteItem
                            )
                        }

                        composable(DashboardDestination.DATA_BAHAN.route) {
                            CatalogScreen(
                                currentUser = user,
                                items = items,
                                fixedCategory = ItemCategory.BAHAN,
                                onRequestLoanForItem = { item ->
                                    loanDialogItem = item
                                    showLoanDialog = true
                                },
                                onSaveItem = viewModel::saveItem,
                                onDeleteItem = viewModel::deleteItem
                            )
                        }

                        composable(DashboardDestination.PEMINJAMAN.route) {
                            BorrowingScreen(
                                currentUser = user,
                                items = items,
                                transactions = transactions,
                                onOpenNewLoan = {
                                    loanDialogItem = null
                                    showLoanDialog = true
                                },
                                onApprove = viewModel::approveLoan,
                                onReject = viewModel::rejectLoan,
                                onRecordPickup = viewModel::recordPickup
                            )
                        }

                        composable(DashboardDestination.PENGEMBALIAN.route) {
                            ReturnScreen(
                                currentUser = user,
                                transactions = transactions,
                                onInspectReturn = viewModel::recordReturn
                            )
                        }

                        composable(DashboardDestination.RIWAYAT.route) {
                            HistoryScreen(
                                currentUser = user,
                                transactions = transactions
                            )
                        }

                        composable(DashboardDestination.LAPORAN.route) {
                            ReportScreen(
                                currentUser = user,
                                items = items,
                                transactions = transactions
                            )
                        }
                    }
                }
            }
        }
    }

    if (showLoanDialog) {
        LoanRequestDialog(
            items = items,
            initialItem = loanDialogItem,
            isSubmitting = isSubmittingLoan,
            externalError = loanSubmitError,
            onDismiss = {
                if (!isSubmittingLoan) {
                    loanSubmitError = null
                    showLoanDialog = false
                }
            },
            onSubmit = { itemId, quantity, borrowDateMillis, expectedReturnDateMillis, purpose ->
                isSubmittingLoan = true
                loanSubmitError = null
                viewModel.submitLoanRequest(
                    itemId = itemId,
                    quantity = quantity,
                    borrowDateMillis = borrowDateMillis,
                    expectedReturnDateMillis = expectedReturnDateMillis,
                    purpose = purpose,
                    onError = { msg ->
                        isSubmittingLoan = false
                        loanSubmitError = msg
                    },
                    onSuccess = {
                        isSubmittingLoan = false
                        loanSubmitError = null
                        showLoanDialog = false
                        navigateTop(DashboardDestination.PEMINJAMAN.route)
                    }
                )
            }
        )
    }
}
