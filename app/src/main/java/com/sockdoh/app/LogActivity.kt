package com.sockdoh.app

import android.os.Bundle
import android.widget.ScrollView
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.appbar.MaterialToolbar
import com.sockdoh.app.theme.ThemeManager
import com.sockdoh.app.vpn.LogStore

class LogActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        ThemeManager.applySavedTheme(this)
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_log)

        val toolbar = findViewById<MaterialToolbar>(R.id.toolbarLog)
        setSupportActionBar(toolbar)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        toolbar.setNavigationOnClickListener { finish() }

        val tvLog = findViewById<TextView>(R.id.tvLogContent)
        val scroll = findViewById<ScrollView>(R.id.scrollLog)
        tvLog.text = LogStore.dump()
        scroll.post { scroll.fullScroll(ScrollView.FOCUS_DOWN) }
    }
}
