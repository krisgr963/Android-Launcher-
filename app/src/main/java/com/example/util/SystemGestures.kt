package com.example.util

import android.annotation.SuppressLint
import android.app.admin.DevicePolicyManager
import android.content.Context
import android.widget.Toast
import com.example.R

object SystemGestures {

    @SuppressLint("WrongConstant")
    fun expandNotificationShade(context: Context): Boolean {
        return runCatching {
            val statusBarService = context.getSystemService("statusbar") ?: return false
            val statusBarManager = Class.forName("android.app.StatusBarManager")
            val expand = statusBarManager.getMethod("expandNotificationsPanel")
            expand.invoke(statusBarService)
            true
        }.getOrDefault(false)
    }

    fun tryLockScreen(context: Context): Boolean {
        val locked = runCatching {
            val dpm = context.getSystemService(DevicePolicyManager::class.java)
            dpm?.lockNow()
            true
        }.getOrDefault(false)
        if (!locked) {
            Toast.makeText(
                context,
                context.getString(R.string.lock_screen_unavailable),
                Toast.LENGTH_SHORT
            ).show()
        }
        return locked
    }
}
