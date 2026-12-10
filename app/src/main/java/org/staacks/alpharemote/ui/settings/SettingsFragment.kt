package org.staacks.alpharemote.ui.settings

import android.Manifest
import android.app.Activity
import android.app.AlertDialog
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothDevice
import android.bluetooth.le.ScanResult
import android.companion.CompanionDeviceManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.IntentSender
import android.content.pm.PackageManager
import android.location.LocationManager
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import android.util.Log
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.app.ActivityCompat
import androidx.compose.runtime.getValue
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.fragment.app.Fragment
import org.staacks.alpharemote.ui.appearance.AppearanceViewModel
import org.staacks.alpharemote.ui.appearance.RuntimeSelfieTheme
import androidx.lifecycle.ViewModelProvider
import org.staacks.alpharemote.ui.appearance.AppSkin
import org.staacks.alpharemote.MainActivity
import org.staacks.alpharemote.R
import org.staacks.alpharemote.service.AlphaRemoteService
import org.staacks.alpharemote.ui.help.HelpDialogFragment
import org.staacks.alpharemote.ui.settings.CompanionDeviceHelper.pairCompanionDevice
import org.staacks.alpharemote.ui.settings.CompanionDeviceHelper.startObservingDevicePresence

class SettingsFragment : Fragment() {

    private lateinit var settingsViewModel: SettingsViewModel

    val onDeviceFoundLauncher = registerForActivityResult(ActivityResultContracts.StartIntentSenderForResult()) { activityResult  ->
        Log.d(MainActivity.TAG, "Activity Result: $activityResult")
        if (activityResult.resultCode == Activity.RESULT_OK) {
            val scanResult: ScanResult? = activityResult.data?.getParcelableExtra(
                CompanionDeviceManager.EXTRA_DEVICE) as? ScanResult
            scanResult?.let { result ->
                if (startObservingDevicePresence(requireContext(), result.device)) {
                    if (!checkNotificationPermissionState())
                        requestNotificationPermission(false)
                }
                checkAssociations()
            }
        }
    }

    override fun onCreateView(
            inflater: LayoutInflater,
            container: ViewGroup?,
            savedInstanceState: Bundle?
    ): View {
        settingsViewModel = ViewModelProvider(this)[SettingsViewModel::class.java]
        val root = ComposeView(requireContext()).apply {
            id = R.id.connection_compose_view
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
        }

        context?.registerReceiver(bondStateReceiver, IntentFilter(BluetoothDevice.ACTION_BOND_STATE_CHANGED))
        context?.registerReceiver(bluetoothStateReceiver, IntentFilter(BluetoothAdapter.ACTION_STATE_CHANGED))
        context?.registerReceiver(locationServiceStateReceiver, IntentFilter(LocationManager.MODE_CHANGED_ACTION))

        checkBluetoothState()
        checkLocationServiceState()
        checkBluetoothPermissionState()
        checkNotificationPermissionState()
        checkAssociations()

        return root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        val appearance = ViewModelProvider(requireActivity())[AppearanceViewModel::class.java]
        (view as ComposeView).setContent {
            val state by settingsViewModel.uiState.collectAsStateWithLifecycle()
            RuntimeSelfieTheme(appearance) { ConnectionScreen(state, ::handleAction) }
        }
    }

    private fun handleAction(action: SettingsViewModel.SettingsUIAction) {
        when (action) {
            SettingsViewModel.SettingsUIAction.PAIR -> pair()
            SettingsViewModel.SettingsUIAction.UNPAIR -> unpair()
            SettingsViewModel.SettingsUIAction.REQUEST_BLUETOOTH_PERMISSION -> requestBluetoothPermission(bluetoothRequestPermissionLauncher, true)
            SettingsViewModel.SettingsUIAction.REQUEST_NOTIFICATION_PERMISSION -> requestNotificationPermission(true)
            SettingsViewModel.SettingsUIAction.HELP_CONNECTION -> HelpDialogFragment().setContent(
                R.string.help_settings_connection_troubleshooting_title,
                R.string.help_settings_connection_troubleshooting_text
            ).show(childFragmentManager, null)
        }
    }

    override fun onResume() {
        super.onResume()

        // While a state change of the location service is captured by a BroadcastReceiver, we
        // have no other method to detect a change of the "Bluetooth Scanning" setting if the user
        // just switched to its settings to toggle it.
        checkLocationServiceState()
        checkBluetoothState()
        checkBluetoothPermissionState()
        checkNotificationPermissionState()
        checkAssociations()
    }

    override fun onDestroyView() {
        super.onDestroyView()
        context?.unregisterReceiver(bondStateReceiver)
        context?.unregisterReceiver(bluetoothStateReceiver)
        context?.unregisterReceiver(locationServiceStateReceiver)
    }

    private val bondStateReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            Log.d(MainActivity.TAG, "SettingsFragment received BluetoothDevice.ACTION_BOND_STATE_CHANGED.")
            checkAssociations()
        }
    }

    private val bluetoothStateReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            Log.d(MainActivity.TAG, "SettingsFragment received BluetoothAdapter.ACTION_STATE_CHANGED.")
            checkBluetoothState()
        }
    }

    private val locationServiceStateReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            Log.d(MainActivity.TAG, "SettingsFragment received LocationManager.MODE_CHANGED_ACTION.")
            checkLocationServiceState()
        }
    }

    private fun pair() {
        if (checkBluetoothPermissionState())
            executePair()
        else
            requestBluetoothPermission(pairAfterBluetoothRequestPermissionLauncher, false)
    }

    private fun executePair() {
        confirmationDialog()
            .setTitle(R.string.settings_camera_add)
            .setMessage(R.string.settings_camera_add_info)
            .setCancelable(true)
            .setPositiveButton(R.string.settings_camera_add_confirm) { dialog, which ->
                pairCompanionDevice(requireContext(), object : CompanionDeviceManager.Callback() {
                    override fun onDeviceFound(chooserLauncher: IntentSender) {
                        Log.d(MainActivity.TAG, "onDeviceFound")
                        onDeviceFoundLauncher.launch(IntentSenderRequest.Builder(chooserLauncher).build(), null)
                    }

                    override fun onFailure(error: CharSequence?) {
                        Log.d(MainActivity.TAG, "onFailure")
                        settingsViewModel.reportErrorState(error.toString())
                    }
                })
            }
            .setNegativeButton(R.string.cancel, null)
            .show()
    }

    private fun unpair() {
        confirmationDialog()
            .setTitle(R.string.settings_camera_remove)
            .setMessage(R.string.settings_camera_remove_question)
            .setCancelable(true)
            .setPositiveButton(R.string.settings_camera_remove_confirm) { dialog, which ->
                CompanionDeviceHelper.unpairCompanionDevice(requireContext())
                AlphaRemoteService.disconnect()
                checkAssociations()
            }
            .setNegativeButton(R.string.cancel, null)
            .show()
    }

    private fun checkBluetoothPermissionState(): Boolean {
        val bluetoothGranted = (ActivityCompat.checkSelfPermission(requireContext(), Manifest.permission.BLUETOOTH_CONNECT) == PackageManager.PERMISSION_GRANTED)
        settingsViewModel.updateBluetoothPermissionState(bluetoothGranted)
        return bluetoothGranted
    }

    private fun checkNotificationPermissionState(): Boolean {
        val notificationsGranted = (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU
                || (ActivityCompat.checkSelfPermission(requireContext(), Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED))
        settingsViewModel.updateNotificationPermissionState(notificationsGranted)
        return notificationsGranted
    }

    private fun requestBluetoothPermission(launcher: ActivityResultLauncher<String>, skipRationale: Boolean) {
        if (!skipRationale && shouldShowRequestPermissionRationale(Manifest.permission.BLUETOOTH_CONNECT)) {
            confirmationDialog()
                .setMessage(R.string.permission_bluetooth_rationale)
                .setPositiveButton(android.R.string.ok) { _, _ -> launcher.launch(Manifest.permission.BLUETOOTH_CONNECT) }
                .setNegativeButton(android.R.string.cancel, null)
                .create()
                .show()
        } else
            launcher.launch(Manifest.permission.BLUETOOTH_CONNECT)
    }

    private fun requestNotificationPermission(skipRationale: Boolean) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU)
            return
        if (skipRationale)
            notificationsRequestPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        else {
            confirmationDialog()
                .setMessage(R.string.permission_notification_rationale)
                .setPositiveButton(android.R.string.ok) { _, _ ->
                    notificationsRequestPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
                }
                .setNegativeButton(android.R.string.cancel, null)
                .create()
                .show()
        }
    }

    private fun confirmationDialog(): AlertDialog.Builder {
        val skin = ViewModelProvider(requireActivity())[AppearanceViewModel::class.java].skin.value
        return if (skin == AppSkin.KAWAII)
            AlertDialog.Builder(requireContext(), R.style.ThemeOverlay_Selfie_KawaiiDialog)
        else AlertDialog.Builder(requireContext())
    }

    private val bluetoothRequestPermissionLauncher = registerForActivityResult(ActivityResultContracts.RequestPermission()) { isGranted ->
        if (isGranted) {
            Log.d(MainActivity.TAG, "Bluetooth permission granted.")
            checkBluetoothPermissionState()
        } else {
            Log.w(MainActivity.TAG, "Bluetooth permission denied.")
        }
    }

    private val pairAfterBluetoothRequestPermissionLauncher = registerForActivityResult(ActivityResultContracts.RequestPermission()) { isGranted ->
        if (isGranted) {
            Log.d(MainActivity.TAG, "Bluetooth permission granted.")
            checkBluetoothPermissionState()
            executePair()
        } else {
            Log.w(MainActivity.TAG, "Bluetooth permission denied.")
        }
    }

    private val notificationsRequestPermissionLauncher = registerForActivityResult(ActivityResultContracts.RequestPermission()) { isGranted ->
        if (isGranted) {
            Log.d(MainActivity.TAG, "Notifications permission granted.")
            checkNotificationPermissionState()
        } else {
            Log.w(MainActivity.TAG, "Notifications permission denied.")
        }
    }

    private fun checkAssociations() {

        val address = CompanionDeviceHelper.getAssociation(requireContext()).firstOrNull()
        val isAssociated = address != null
        val isBonded = isAssociated && try {
            BluetoothAdapter.getDefaultAdapter().getRemoteDevice(address).bondState == BluetoothDevice.BOND_BONDED
        } catch (_: SecurityException) {
            false
        }

        settingsViewModel.updateAssociationState(address, isAssociated, isBonded)
    }

    private fun checkBluetoothState() {
        val enabled = BluetoothAdapter.getDefaultAdapter().state == BluetoothAdapter.STATE_ON
        settingsViewModel.updateBluetoothState(enabled)
    }

    private fun checkLocationServiceState() {
        val locationManager = context?.getSystemService(Context.LOCATION_SERVICE) as LocationManager
        val bleScanning = try {
            Settings.Global.getInt(context?.contentResolver, "ble_scan_always_enabled") == 1
        } catch (_: Exception) {
            true // In this case, the setting has probably never been touched, which should be fine.
        }
        settingsViewModel.updateLocationServiceState(locationManager.isLocationEnabled, bleScanning)
    }

}
