package com.sail.carlauncher.radio

import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.widget.Toast

object NativeRadioLauncher {

    private val oemRadioPackages = listOf(
        "com.syu.radio",
        "com.ts.radio",
        "com.forfan.car.radio",
        "com.qf.radio",
        "com.tw.radio",
        "com.microntek.radio"
    )

    fun isRadioAvailable(context: Context): Boolean {
        return findRadioLaunchIntent(context) != null
    }

    fun openRadio(context: Context): Boolean {
        val intent = findRadioLaunchIntent(context)
        if (intent == null) {
            Toast.makeText(context, "Radio FM no disponible", Toast.LENGTH_SHORT).show()
            return false
        }
        return try {
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            context.startActivity(intent)
            true
        } catch (_: Exception) {
            Toast.makeText(context, "No se pudo abrir Radio FM", Toast.LENGTH_SHORT).show()
            false
        }
    }

    fun findRadioLaunchIntent(context: Context): Intent? {
        val pm = context.packageManager

        for (pkg in oemRadioPackages) {
            val oemIntent = pm.getLaunchIntentForPackage(pkg)
            if (oemIntent != null) {
                return oemIntent
            }
        }

        val queryIntent = Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER)
        val activities = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.queryIntentActivities(queryIntent, PackageManager.ResolveInfoFlags.of(0L))
        } else {
            @Suppress("DEPRECATION")
            pm.queryIntentActivities(queryIntent, 0)
        }

        val match = activities.firstOrNull { info ->
            val pkg = info.activityInfo?.packageName.orEmpty()
            if (pkg.isBlank() || pkg == context.packageName) return@firstOrNull false
            val label = info.loadLabel(pm).toString()
            label.equals("Radio", ignoreCase = true) ||
                label.contains("FM Radio", ignoreCase = true) ||
                pkg.contains("radio", ignoreCase = true)
        } ?: return null

        val matchedPkg = match.activityInfo.packageName
        return pm.getLaunchIntentForPackage(matchedPkg) ?: Intent(Intent.ACTION_MAIN).apply {
            addCategory(Intent.CATEGORY_LAUNCHER)
            setClassName(matchedPkg, match.activityInfo.name)
        }
    }
}
