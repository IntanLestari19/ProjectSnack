package com.example.ilw_pocky.Home.info

import android.os.Bundle
import android.view.MenuItem
import androidx.appcompat.app.AppCompatActivity
import com.example.ilw_pocky.R
import com.example.ilw_pocky.databinding.ActivityInfoPalmventoryBinding

class InfoPalmventoryActivity : AppCompatActivity() {

    private lateinit var binding: ActivityInfoPalmventoryBinding

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityInfoPalmventoryBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // Toolbar + tombol back
        setSupportActionBar(binding.toolbar)
        supportActionBar?.apply {
            title = "Info Aplikasi"
            subtitle = getString(R.string.app_sawit)
            setDisplayHomeAsUpEnabled(true)
            setDisplayShowHomeEnabled(true)
            setHomeAsUpIndicator(R.drawable.ic_arrow_back)
        }

        val fragmentsList = listOf(
            InfoSlide1Fragment(),
            InfoSlide2Fragment(),
            InfoSlide3Fragment()
        )
        val adapter = InfoFragmentAdapter(this, fragmentsList)
        binding.infoViewPager.adapter = adapter

        binding.dotIndicator.attachTo(binding.infoViewPager)
    }

    override fun onOptionsItemSelected(item: MenuItem): Boolean {
        if (item.itemId == android.R.id.home) {
            onBackPressedDispatcher.onBackPressed()
            return true
        }
        return super.onOptionsItemSelected(item)
    }
}
