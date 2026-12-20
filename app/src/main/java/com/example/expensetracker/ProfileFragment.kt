package com.example.expensetracker

import android.Manifest
import android.app.Activity
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.net.Uri
import android.os.Bundle
import android.provider.Settings
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.widget.ImageView
import android.widget.TextView
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.core.content.FileProvider
import androidx.fragment.app.Fragment
import com.google.android.material.button.MaterialButton
import com.google.android.material.floatingactionbutton.FloatingActionButton
import com.google.android.material.switchmaterial.SwitchMaterial
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import kotlin.math.abs

class ProfileFragment : Fragment() {

    private lateinit var ivProfileImage: ImageView
    private lateinit var tvProfileInitials: TextView
    private lateinit var tvProfileName: TextView
    private lateinit var tvAccountStatus: TextView
    private lateinit var btnRemovePhoto: TextView
    private lateinit var tvStatTxCount: TextView
    private lateinit var tvStatBudgetUsed: TextView
    private lateinit var tvStatNetBalance: TextView
    private lateinit var layoutGuestCloudCard: View
    private lateinit var layoutSignedInCloudCard: View
    private lateinit var btnProfileGoogleSignIn: MaterialButton
    private lateinit var rowCloudSync: View
    private lateinit var rowExportCsv: View
    private lateinit var rowPrivacyPolicy: View
    private lateinit var rowLogOut: View
    private lateinit var dividerLogOut: View
    private lateinit var rowDeleteAccount: View
    private lateinit var dividerDeleteAccount: View
    private lateinit var rowResetProfile: View
    private lateinit var switchMfsAutoDetect: SwitchMaterial
    private lateinit var tvMfsAutoDetectSubtitle: TextView
    private var pendingMfsEnable = false
    private var ignoreMfsSwitchChange = false

    private fun saveCroppedAvatar(bitmap: Bitmap) {
        val file = File(requireContext().filesDir, "profile_avatar.jpg")
        FileOutputStream(file).use { out ->
            bitmap.compress(Bitmap.CompressFormat.JPEG, 90, out)
        }
        val uriString = Uri.fromFile(file).toString()
        UserManager.saveProfileImageUri(requireContext(), uriString)
        updateProfileAvatar(uriString)
        CloudSyncManager.saveProfilePhoto(bitmap)
        AppFeedback.show(requireActivity(), "Profile picture updated", AppFeedback.Tone.SUCCESS)
    }

    private fun removeProfilePhoto() {
        UserManager.saveProfileImageUri(requireContext(), null)
        File(requireContext().filesDir, "profile_avatar.jpg").delete()
        updateProfileAvatar(null)
        CloudSyncManager.clearProfilePhoto()
        AppFeedback.show(requireActivity(), "Photo removed")
    }

    private val pickImageLauncher = registerForActivityResult(
        ActivityResultContracts.GetContent()
    ) { uri: Uri? ->
        if (uri != null && isAdded) {
            val decoded = SnapImageUtils.decodeBitmap(requireContext(), uri)
            if (decoded != null) {
                AppDialogs.showPhotoCropDialog(requireContext(), decoded) { cropped ->
                    if (isAdded) saveCroppedAvatar(cropped)
                }
            } else {
                val savedUri = persistPickedImage(uri) ?: uri.toString()
                UserManager.saveProfileImageUri(requireContext(), savedUri)
                updateProfileAvatar(savedUri)
                AppFeedback.show(requireActivity(), "Profile picture updated", AppFeedback.Tone.SUCCESS)
            }
        }
    }

    private val takePhotoLauncher = registerForActivityResult(
        ActivityResultContracts.TakePicturePreview()
    ) { bitmap: Bitmap? ->
        if (bitmap != null && isAdded) {
            AppDialogs.showPhotoCropDialog(requireContext(), bitmap) { cropped ->
                if (isAdded) saveCroppedAvatar(cropped)
            }
        }
    }

    private val requestCameraPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted && isAdded) {
            takePhotoLauncher.launch(null)
        } else if (isAdded) {
            AppFeedback.show(requireActivity(), "Camera permission denied", AppFeedback.Tone.ERROR)
        }
    }

    private val googleSignInLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            AuthManager.handleSignInResult(
                context = requireContext(),
                data = result.data,
                onSuccess = { user ->
                    val name = UserManager.getUserName(requireContext()).ifEmpty { user.displayName ?: "" }
                    tvProfileName.text = name.ifEmpty { "Guest" }
                    updateInitials(name)
                    updateAuthUI()
                    AppFeedback.show(requireActivity(), "Signed in! Syncing data...", AppFeedback.Tone.SUCCESS)
                    CloudSyncManager.syncNow(requireContext()) { ok, msg ->
                        if (isAdded) {
                            refreshStats()
                            if (ok) {
                                (activity as? MainActivity)?.showBanner(
                                    MainActivity.BannerTone.SUCCESS,
                                    "Backup complete",
                                    msg
                                )
                            } else {
                                AppFeedback.show(requireActivity(), msg, AppFeedback.Tone.ERROR)
                            }
                        }
                    }
                },
                onError = { msg ->
                    if (isAdded) AppFeedback.show(requireActivity(), msg, AppFeedback.Tone.ERROR)
                }
            )
        }
    }

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View? {
        return inflater.inflate(R.layout.fragment_profile, container, false)
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)
        view.applySystemBarInsets()
        (activity as? MainActivity)?.attachNavAutoHide(view)

        ivProfileImage = view.findViewById(R.id.ivProfileImage)
        tvProfileInitials = view.findViewById(R.id.tvProfileInitials)
        tvProfileName = view.findViewById(R.id.tvProfileName)
        tvAccountStatus = view.findViewById(R.id.tvAccountStatus)
        btnRemovePhoto = view.findViewById(R.id.btnRemovePhoto)
        tvStatTxCount = view.findViewById(R.id.tvStatTxCount)
        tvStatBudgetUsed = view.findViewById(R.id.tvStatBudgetUsed)
        tvStatNetBalance = view.findViewById(R.id.tvStatNetBalance)
        layoutGuestCloudCard = view.findViewById(R.id.layoutGuestCloudCard)
        layoutSignedInCloudCard = view.findViewById(R.id.layoutSignedInCloudCard)
        btnProfileGoogleSignIn = view.findViewById(R.id.btnProfileGoogleSignIn)
        rowCloudSync = view.findViewById(R.id.rowCloudSync)
        rowExportCsv = view.findViewById(R.id.rowExportCsv)
        val rowQuickGuide = view.findViewById<View>(R.id.rowQuickGuide)
        rowPrivacyPolicy = view.findViewById(R.id.rowPrivacyPolicy)
        rowLogOut = view.findViewById(R.id.rowLogOut)
        dividerLogOut = view.findViewById(R.id.dividerLogOut)
        rowDeleteAccount = view.findViewById(R.id.rowDeleteAccount)
        dividerDeleteAccount = view.findViewById(R.id.dividerDeleteAccount)
        rowResetProfile = view.findViewById(R.id.rowResetProfile)
        ivProfileImage.clipToOutline = true

        val fabChangePhoto = view.findViewById<FloatingActionButton>(R.id.fabChangePhoto)
        val rowProfileNameHeader = view.findViewById<View>(R.id.rowProfileNameHeader)
        val switchThemeMode = view.findViewById<SwitchMaterial>(R.id.switchThemeMode)
        val switchDailyReminder = view.findViewById<SwitchMaterial>(R.id.switchDailyReminder)
        val switchHaptic = view.findViewById<SwitchMaterial>(R.id.switchHaptic)
        switchMfsAutoDetect = view.findViewById(R.id.switchMfsAutoDetect)
        tvMfsAutoDetectSubtitle = view.findViewById(R.id.tvMfsAutoDetectSubtitle)
        val rowMonthlyBudget = view.findViewById<View>(R.id.rowMonthlyBudget)
        val tvProfileBudgetValue = view.findViewById<TextView>(R.id.tvProfileBudgetValue)

        fun styleSwitch(sw: SwitchMaterial, checked: Boolean) {
            val thumbColor = if (checked) {
                android.graphics.Color.WHITE
            } else {
                ContextCompat.getColor(requireContext(), R.color.text_secondary)
            }
            val trackColor = ContextCompat.getColor(
                requireContext(),
                if (checked) R.color.lime else R.color.bg_chip
            )
            sw.thumbTintList = android.content.res.ColorStateList.valueOf(thumbColor)
            sw.trackTintList = android.content.res.ColorStateList.valueOf(trackColor)
        }

        // Theme switch
        val isDark = UserManager.isDarkMode(requireContext())
        switchThemeMode.isChecked = isDark
        styleSwitch(switchThemeMode, isDark)
        switchThemeMode.setOnCheckedChangeListener { _, checked ->
            HapticHelper.tap(switchThemeMode)
            styleSwitch(switchThemeMode, checked)
            UserManager.setDarkMode(requireContext(), checked)
        }

        // Daily reminder switch
        val reminderOn = UserManager.isDailyReminderEnabled(requireContext())
        switchDailyReminder.isChecked = reminderOn
        styleSwitch(switchDailyReminder, reminderOn)
        switchDailyReminder.setOnCheckedChangeListener { _, checked ->
            HapticHelper.tap(switchDailyReminder)
            styleSwitch(switchDailyReminder, checked)
            UserManager.setDailyReminderEnabled(requireContext(), checked)
            if (checked) {
                (activity as? MainActivity)?.requestNotificationsWithRationale()
                AppFeedback.show(requireActivity(), "Daily reminder enabled", AppFeedback.Tone.SUCCESS)
            } else {
                NotificationHelper.cancelDailyReminder(requireContext())
                AppFeedback.show(requireActivity(), "Daily reminder turned off")
            }
        }

        // Haptic feedback switch
        val hapticOn = UserManager.isHapticEnabled(requireContext())
        switchHaptic.isChecked = hapticOn
        styleSwitch(switchHaptic, hapticOn)
        switchHaptic.setOnCheckedChangeListener { _, checked ->
            styleSwitch(switchHaptic, checked)
            UserManager.setHapticEnabled(requireContext(), checked)
            if (checked) {
                HapticHelper.tap(switchHaptic)
                AppFeedback.show(requireActivity(), "Haptic feedback enabled", AppFeedback.Tone.SUCCESS)
            } else {
                AppFeedback.show(requireActivity(), "Haptic feedback turned off")
            }
        }

        // MFS & SMS auto-detect switch
        syncMfsAutoDetectUi()
        switchMfsAutoDetect.setOnCheckedChangeListener { _, checked ->
            if (ignoreMfsSwitchChange) return@setOnCheckedChangeListener
            HapticHelper.tap(switchMfsAutoDetect)
            if (checked) {
                if (MfsNotificationListenerService.isPermissionGranted(requireContext())) {
                    UserManager.setMfsAutoDetectEnabled(requireContext(), true)
                    syncMfsAutoDetectUi()
                    (activity as? MainActivity)?.requestNotificationsWithRationale()
                    AppFeedback.show(requireActivity(), "Auto-detect enabled", AppFeedback.Tone.SUCCESS)
                } else {
                    // Revert visually until user grants Notification Access in system settings
                    syncMfsAutoDetectUi()
                    AppDialogs.showPermissionDialog(
                        context = requireContext(),
                        iconRes = R.drawable.ic_sms,
                        title = "Allow notification access?",
                        message = "SpendSnap reads bKash, Nagad, Rocket & Bank alert notifications on-device to auto-log your transactions. Nothing else is stored.",
                        onAllow = {
                            pendingMfsEnable = true
                            startActivity(Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS))
                        }
                    )
                }
            } else {
                pendingMfsEnable = false
                UserManager.setMfsAutoDetectEnabled(requireContext(), false)
                syncMfsAutoDetectUi()
                AppFeedback.show(requireActivity(), "Auto-detect turned off")
            }
        }

        // Monthly budget dialog
        fun updateBudgetLabel() {
            val budget = UserManager.getEffectiveMonthlyBudget(requireContext())
            tvProfileBudgetValue.text = if (UserManager.isAutoBudgetFromIncome(requireContext())) {
                "Auto (${Format.taka(budget)}) ›"
            } else {
                "${Format.taka(budget)} ›"
            }
        }
        updateBudgetLabel()

        rowMonthlyBudget.setOnClickListener {
            HapticHelper.tap(rowMonthlyBudget)
            val currentBudget = UserManager.getEffectiveMonthlyBudget(requireContext())
            AppDialogs.showBudgetDialog(
                context = requireContext(),
                currentBudget = if (currentBudget > 0L) currentBudget else UserManager.getMonthlyBudget(requireContext()),
                onUseAutoIncome = {
                    updateBudgetLabel()
                    refreshStats()
                    AppFeedback.show(
                        requireActivity(),
                        "Budget set to Auto (Monthly Income)",
                        AppFeedback.Tone.SUCCESS
                    )
                }
            ) { newBudget ->
                UserManager.saveMonthlyBudget(requireContext(), newBudget)
                updateBudgetLabel()
                refreshStats()
                CloudSyncManager.saveProfile(UserManager.getUserName(requireContext()), newBudget)
                AppFeedback.show(
                    requireActivity(),
                    "Budget set to ${Format.taka(newBudget)}",
                    AppFeedback.Tone.SUCCESS
                )
            }
        }

        // Populate current user info
        val currentName = UserManager.getUserName(requireContext())
        tvProfileName.text = currentName.ifEmpty { "Guest" }
        updateProfileAvatar(UserManager.getProfileImageUri(requireContext()))
        updateAuthUI()
        refreshStats()

        rowProfileNameHeader.setOnClickListener {
            HapticHelper.tap(rowProfileNameHeader)
            showEditNameDialog()
        }

        fabChangePhoto.setOnClickListener {
            HapticHelper.tap(fabChangePhoto)
            val hasPhoto = !UserManager.getProfileImageUri(requireContext()).isNullOrEmpty()
            AppDialogs.showPhotoOptionsSheet(
                context = requireContext(),
                hasPhoto = hasPhoto,
                onTakePhoto = { handleTakePhoto() },
                onChooseGallery = { pickImageLauncher.launch("image/*") },
                onRemovePhoto = { removeProfilePhoto() }
            )
        }

        btnRemovePhoto.setOnClickListener {
            HapticHelper.tap(btnRemovePhoto)
            removeProfilePhoto()
        }

        btnProfileGoogleSignIn.setOnClickListener {
            HapticHelper.tap(btnProfileGoogleSignIn)
            googleSignInLauncher.launch(AuthManager.signInIntent(requireActivity()))
        }

        rowCloudSync.setOnClickListener {
            HapticHelper.tap(rowCloudSync)
            AppFeedback.show(requireActivity(), "Syncing with cloud...")
            CloudSyncManager.syncNow(requireContext()) { ok, msg ->
                if (isAdded) {
                    refreshStats()
                    if (ok) {
                        (activity as? MainActivity)?.showBanner(
                            MainActivity.BannerTone.SUCCESS,
                            "Backup complete",
                            msg
                        )
                    } else {
                        AppFeedback.show(
                            requireActivity(),
                            msg,
                            AppFeedback.Tone.ERROR,
                            actionLabel = "RETRY",
                            onAction = { rowCloudSync.performClick() }
                        )
                    }
                }
            }
        }

        rowExportCsv.setOnClickListener {
            HapticHelper.tap(rowExportCsv)
            val transactions = TransactionRepository.getAll(requireContext())
            if (transactions.isEmpty()) {
                AppFeedback.show(requireActivity(), "No transactions to export yet")
                return@setOnClickListener
            }
            AppDialogs.showExportFormatSheet(
                context = requireContext(),
                onExportPdf = { exportTransactions(transactions, asPdf = true) },
                onExportCsv = { exportTransactions(transactions, asPdf = false) }
            )
        }
        rowQuickGuide.setOnClickListener {
            HapticHelper.tap(rowQuickGuide)
            AppDialogs.showQuickGuideDialog(requireContext())
        }
        rowPrivacyPolicy.setOnClickListener {
            HapticHelper.tap(rowPrivacyPolicy)
            AppDialogs.showPrivacyPolicyDialog(requireContext())
        }
        rowLogOut.setOnClickListener {
            HapticHelper.tap(rowLogOut)
            confirmLogOut()
        }
        rowDeleteAccount.setOnClickListener {
            HapticHelper.tap(rowDeleteAccount)
            confirmDeleteAccount()
        }
        rowResetProfile.setOnClickListener {
            HapticHelper.tap(rowResetProfile)
            confirmReset()
        }
    }

    override fun onResume() {
        super.onResume()
        if (isAdded) {
            val permGranted = MfsNotificationListenerService.isPermissionGranted(requireContext())
            if (pendingMfsEnable) {
                pendingMfsEnable = false
                if (permGranted) {
                    UserManager.setMfsAutoDetectEnabled(requireContext(), true)
                    (activity as? MainActivity)?.requestNotificationsWithRationale()
                    AppFeedback.show(requireActivity(), "Auto-detect enabled", AppFeedback.Tone.SUCCESS)
                } else {
                    UserManager.setMfsAutoDetectEnabled(requireContext(), false)
                }
            } else if (!permGranted && UserManager.isMfsAutoDetectEnabled(requireContext())) {
                UserManager.setMfsAutoDetectEnabled(requireContext(), false)
            }
            syncMfsAutoDetectUi()
            refreshStats()
            updateAuthUI()
        }
    }

    private fun syncMfsAutoDetectUi() {
        if (!::switchMfsAutoDetect.isInitialized) return
        val ctx = requireContext()
        val permGranted = MfsNotificationListenerService.isPermissionGranted(ctx)
        val enabled = UserManager.isMfsAutoDetectEnabled(ctx) && permGranted
        ignoreMfsSwitchChange = true
        switchMfsAutoDetect.isChecked = enabled
        ignoreMfsSwitchChange = false

        val thumbColor = if (enabled) {
            android.graphics.Color.WHITE
        } else {
            ContextCompat.getColor(ctx, R.color.text_secondary)
        }
        val trackColor = ContextCompat.getColor(ctx, if (enabled) R.color.lime else R.color.bg_chip)
        switchMfsAutoDetect.thumbTintList = android.content.res.ColorStateList.valueOf(thumbColor)
        switchMfsAutoDetect.trackTintList = android.content.res.ColorStateList.valueOf(trackColor)

        tvMfsAutoDetectSubtitle.text = when {
            enabled -> "Active for bKash, Nagad & Bank alerts"
            !permGranted -> "Grant Notification Access to enable"
            else -> "Off · bKash, Nagad & Bank alerts"
        }
    }

    private fun handleTakePhoto() {
        val granted = ContextCompat.checkSelfPermission(
            requireContext(),
            Manifest.permission.CAMERA
        ) == PackageManager.PERMISSION_GRANTED

        if (granted) {
            takePhotoLauncher.launch(null)
        } else {
            AppDialogs.showPermissionDialog(
                context = requireContext(),
                iconRes = R.drawable.ic_camera,
                title = "Allow camera access?",
                message = "SpendSnap uses the camera only to take your profile photo. Photos stay on this device.",
                onAllow = {
                    requestCameraPermissionLauncher.launch(Manifest.permission.CAMERA)
                }
            )
        }
    }

    private fun showEditNameDialog() {
        AppDialogs.showEditNameDialog(
            context = requireContext(),
            currentName = UserManager.getUserName(requireContext())
        ) { updatedName ->
            UserManager.saveUserName(requireContext(), updatedName)
            tvProfileName.text = updatedName
            updateInitials(updatedName)
            CloudSyncManager.saveProfile(updatedName, UserManager.getMonthlyBudget(requireContext()))
            AppFeedback.show(requireActivity(), "Changes saved", AppFeedback.Tone.SUCCESS)
        }
    }

    private fun refreshStats() {
        val transactions = TransactionRepository.getAll(requireContext())
        tvStatTxCount.text = transactions.size.toString()

        val now = Calendar.getInstance()
        val currentMonth = now.get(Calendar.MONTH)
        val currentYear = now.get(Calendar.YEAR)

        var monthExpense = 0L
        var totalIncome = 0L
        var totalExpense = 0L
        val txCal = Calendar.getInstance()

        for (tx in transactions) {
            if (tx.isIncome) {
                totalIncome += tx.amount
            } else {
                totalExpense += tx.amount
                txCal.timeInMillis = tx.timeMillis
                if (txCal.get(Calendar.MONTH) == currentMonth && txCal.get(Calendar.YEAR) == currentYear) {
                    monthExpense += tx.amount
                }
            }
        }

        val budget = UserManager.getEffectiveMonthlyBudget(requireContext(), transactions)
        val usedPercent = UserManager.resolveBudgetUsagePct(monthExpense, budget)
        tvStatBudgetUsed.text = "$usedPercent%"

        val net = totalIncome - totalExpense
        tvStatNetBalance.text = if (net < 0) "− ${Format.taka(abs(net))}" else Format.taka(net)
    }

    private fun updateAuthUI() {
        val user = AuthManager.currentUser()
        if (user != null) {
            val email = user.email ?: "Connected"
            tvAccountStatus.text = "$email · Cloud Sync On"
            layoutGuestCloudCard.visibility = View.GONE
            layoutSignedInCloudCard.visibility = View.VISIBLE
            rowLogOut.visibility = View.VISIBLE
            dividerLogOut.visibility = View.VISIBLE
            rowDeleteAccount.visibility = View.VISIBLE
            dividerDeleteAccount.visibility = View.VISIBLE
        } else {
            tvAccountStatus.text = "Offline Mode · Guest"
            layoutGuestCloudCard.visibility = View.VISIBLE
            layoutSignedInCloudCard.visibility = View.GONE
            rowLogOut.visibility = View.GONE
            dividerLogOut.visibility = View.GONE
            rowDeleteAccount.visibility = View.GONE
            dividerDeleteAccount.visibility = View.GONE
        }
    }

    private fun clearLocalSessionData(appCtx: android.content.Context) {
        TransactionRepository.clearAll(appCtx)
        SmartIconResolver.clearCustomIconOverrides(appCtx)
        UserManager.resetUserData(appCtx)
        NotificationHelper.cancelDailyReminder(appCtx)
        File(appCtx.filesDir, "profile_avatar.jpg").delete()
    }

    private fun confirmLogOut() {
        AppDialogs.showLogOutDialog(requireContext()) {
            HapticHelper.confirm(rowLogOut)
            val appCtx = requireContext().applicationContext
            AuthManager.signOut(appCtx) {
                clearLocalSessionData(appCtx)
                UserManager.setFirstTimeRequired(appCtx)
                if (!isAdded) return@signOut
                val intent = Intent(requireContext(), WelcomeActivity::class.java)
                intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                startActivity(intent)
                requireActivity().finish()
            }
        }
    }

    private fun exportTransactions(transactions: List<Transaction>, asPdf: Boolean) {
        try {
            val exportsDir = File(requireContext().cacheDir, "exports").apply { mkdirs() }
            val stamp = SimpleDateFormat("yyyyMMdd_HHmm", Locale.US).format(Date())
            val outFile = if (asPdf) {
                File(exportsDir, "SpendSnap_$stamp.pdf").also { file ->
                    TransactionPdfExporter.exportToFile(
                        transactions = transactions,
                        userName = UserManager.getUserName(requireContext()),
                        outFile = file
                    )
                }
            } else {
                File(exportsDir, "SpendSnap_$stamp.csv").also { csvFile ->
                    val dateFmt = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US)
                    csvFile.bufferedWriter().use { out ->
                        out.appendLine("ID,Date,Title,Category,Type,Amount (BDT)")
                        for (tx in transactions) {
                            val date = dateFmt.format(Date(tx.timeMillis))
                            val safeTitle = "\"${tx.title.replace("\"", "\"\"")}\""
                            val type = if (tx.isIncome) "Income" else "Expense"
                            out.appendLine("${tx.id},$date,$safeTitle,${tx.category.label},$type,${tx.amount}")
                        }
                    }
                }
            }

            val uri = FileProvider.getUriForFile(
                requireContext(),
                "${requireContext().packageName}.fileprovider",
                outFile
            )
            val shareIntent = Intent(Intent.ACTION_SEND).apply {
                type = if (asPdf) "application/pdf" else "text/csv"
                putExtra(Intent.EXTRA_STREAM, uri)
                putExtra(Intent.EXTRA_SUBJECT, "SpendSnap Statement ($stamp)")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            val chooserTitle = if (asPdf) "Export SpendSnap PDF" else "Export SpendSnap CSV"
            startActivity(Intent.createChooser(shareIntent, chooserTitle))
        } catch (e: Exception) {
            AppFeedback.show(requireActivity(), e.localizedMessage ?: "Export failed", AppFeedback.Tone.ERROR)
        }
    }

    private fun confirmDeleteAccount() {
        AppDialogs.showDeleteAccountDialog(requireContext()) {
            HapticHelper.confirm(rowDeleteAccount)
            val appCtx = requireContext().applicationContext
            AppFeedback.show(requireActivity(), "Deleting account...")
            CloudSyncManager.deleteAllCloudData { cloudOk, cloudErr ->
                if (!cloudOk) {
                    if (isAdded) {
                        AppFeedback.show(
                            requireActivity(),
                            cloudErr ?: "Failed to delete cloud data",
                            AppFeedback.Tone.ERROR
                        )
                    }
                    return@deleteAllCloudData
                }
                AuthManager.deleteAccount(
                    context = appCtx,
                    onSuccess = {
                        clearLocalSessionData(appCtx)
                        if (!isAdded) return@deleteAccount
                        val intent = Intent(requireContext(), WelcomeActivity::class.java)
                        intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                        startActivity(intent)
                        requireActivity().finish()
                    },
                    onError = { msg ->
                        if (isAdded) AppFeedback.show(requireActivity(), msg, AppFeedback.Tone.ERROR)
                    }
                )
            }
        }
    }

    private fun confirmReset() {
        AppDialogs.showResetDialog(requireContext()) {
            HapticHelper.confirm(rowResetProfile)
            val appCtx = requireContext().applicationContext
            clearLocalSessionData(appCtx)
            AuthManager.signOut(appCtx) {
                if (!isAdded) return@signOut
                val intent = Intent(requireContext(), WelcomeActivity::class.java)
                intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
                startActivity(intent)
                requireActivity().finish()
            }
        }
    }

    private fun persistPickedImage(uri: Uri): String? {
        return try {
            val file = File(requireContext().filesDir, "profile_avatar.jpg")
            requireContext().contentResolver.openInputStream(uri)?.use { input ->
                FileOutputStream(file).use { output ->
                    input.copyTo(output)
                }
            } ?: return null
            Uri.fromFile(file).toString()
        } catch (_: Exception) {
            null
        }
    }

    private fun updateProfileAvatar(uriString: String?) {
        val name = UserManager.getUserName(requireContext())
        if (!uriString.isNullOrEmpty()) {
            try {
                ivProfileImage.setImageURI(null)
                ivProfileImage.setImageURI(Uri.parse(uriString))
                ivProfileImage.visibility = View.VISIBLE
                tvProfileInitials.visibility = View.GONE
                btnRemovePhoto.visibility = View.VISIBLE
                return
            } catch (_: Exception) {
            }
        }

        ivProfileImage.visibility = View.GONE
        tvProfileInitials.visibility = View.VISIBLE
        btnRemovePhoto.visibility = View.GONE
        updateInitials(name)
    }

    private fun updateInitials(name: String) {
        val initials = name.split(" ")
            .filter { it.isNotEmpty() }
            .take(2)
            .joinToString("") { it.first().uppercase() }
        tvProfileInitials.text = initials.ifEmpty { "SS" }
    }
}
