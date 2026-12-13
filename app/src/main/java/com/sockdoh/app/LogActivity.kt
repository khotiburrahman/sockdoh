package com.sockdoh.app

import android.os.Bundle
import android.widget.Button
import android.widget.TextView
import androidx.appcompat.app.AppCompatActivity
import com.google.android.material.appbar.MaterialToolbar

class LogActivity : AppCompatActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        ThemeManager.applyTheme(this)
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_log)

        val toolbarLog = findViewById<MaterialToolbar>(R.id.toolbarLog)
        setSupportActionBar(toolbarLog)
        supportActionBar?.setDisplayHomeAsUpEnabled(true)
        toolbarLog.setNavigationOnClickListener { finish() }

        val tvLogOutput = findViewById<TextView>(R.id.tvLogOutput)
        val btnClearLog = findViewById<Button>(R.id.btnClearLog)

        tvLogOutput.text = "SockDoH Engine Ready.\nUse D-Pad / Remote to navigate."

        btnClearLog.setOnClickListener {
            tvLogOutput.text = ""
        }
    }
}
