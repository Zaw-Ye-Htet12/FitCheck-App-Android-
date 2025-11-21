package com.example.fitcheck.core.utils

import android.content.Context
import android.text.Spannable
import android.text.SpannableString
import android.text.style.ForegroundColorSpan
import androidx.core.content.ContextCompat
import com.example.fitcheck.R
import java.util.*

object AppUtils {

    fun getGreetingMessage(): String {
        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        return when (hour) {
            in 0..11 -> "Good morning!"
            in 12..17 -> "Good afternoon!"
            else -> "Good evening!"
        }
    }

    fun highlightUserName(context: Context, fullText: String, userName: String): Spannable {
        val spannable = SpannableString(fullText)
        val start = fullText.indexOf(userName)
        val end = start + userName.length

        val purple = ContextCompat.getColor(context, R.color.colorPrimary)
        spannable.setSpan(
            ForegroundColorSpan(purple),
            start, end,
            Spannable.SPAN_EXCLUSIVE_EXCLUSIVE
        )
        return spannable
    }
}
