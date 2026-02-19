package com.example.weatherapp.presentation.forecast

import android.view.LayoutInflater
import android.view.ViewGroup
import androidx.recyclerview.widget.RecyclerView
import coil.load
import com.example.weatherapp.R
import com.example.weatherapp.data.model.ForecastItem
import com.example.weatherapp.databinding.ItemForecastBinding
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class ForecastAdapter : RecyclerView.Adapter<ForecastAdapter.ViewHolder>() {

    private var items = listOf<ForecastItem>()

    fun submitList(list: List<ForecastItem>) {
        items = list
        notifyDataSetChanged()
    }

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): ViewHolder {
        val binding = ItemForecastBinding.inflate(
            LayoutInflater.from(parent.context), parent, false
        )
        return ViewHolder(binding)
    }

    override fun onBindViewHolder(holder: ViewHolder, position: Int) {
        holder.bind(items[position])
    }

    override fun getItemCount() = items.size

    class ViewHolder(private val binding: ItemForecastBinding) :
        RecyclerView.ViewHolder(binding.root) {

        private val dateFormat = SimpleDateFormat("dd MMM yyyy - HH:mm", Locale("tr"))

        fun bind(item: ForecastItem) {
            binding.apply {
                val date = Date(item.dt * 1000)
                dateText.text = dateFormat.format(date)

                temperatureText.text = "${item.main.temp.toInt()}°C"
                descriptionText.text = item.weather.firstOrNull()?.description ?: ""
                humidityText.text = "💧 ${item.main.humidity}%"
                windText.text = "🌬️ ${item.wind.speed.toInt()} km/h"

                item.weather.firstOrNull()?.icon?.let { icon ->
                    val iconUrl = "https://openweathermap.org/img/wn/${icon}@2x.png"
                    weatherIcon.load(iconUrl) {
                        crossfade(true)
                        placeholder(R.drawable.ic_launcher_background)
                    }
                }
            }
        }
    }
}