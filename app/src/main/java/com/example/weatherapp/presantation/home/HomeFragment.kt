package com.example.weatherapp.presentation.home

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import android.view.inputmethod.EditorInfo
import android.view.inputmethod.InputMethodManager
import android.widget.ArrayAdapter
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.app.ActivityCompat
import androidx.core.view.isVisible
import androidx.fragment.app.Fragment
import androidx.fragment.app.viewModels
import androidx.lifecycle.lifecycleScope
import coil.load
import com.example.weatherapp.R
import com.example.weatherapp.databinding.FragmentHomeBinding
import com.example.weatherapp.presentation.forecast.ForecastFragment
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationServices
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.launch

@AndroidEntryPoint
class HomeFragment : Fragment() {

    private var _binding: FragmentHomeBinding? = null
    private val binding get() = _binding!!
    private val viewModel: HomeViewModel by viewModels()

    private lateinit var fusedLocationClient: FusedLocationProviderClient
    private var currentLat = 41.0082
    private var currentLon = 28.9784

    // Arama geçmişi
    private val searchHistory = mutableListOf<String>()
    private lateinit var searchAdapter: ArrayAdapter<String>

    private val locationPermissionRequest = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        when {
            permissions[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
                    permissions[Manifest.permission.ACCESS_COARSE_LOCATION] == true -> {
                // İzin verildi, konumu al
                getCurrentLocation()
            }
            else -> {
                // İzin verilmedi, son konum veya rastgele başkent
                Toast.makeText(
                    context,
                    "Konum izni verilmedi. Son konum veya varsayılan şehir gösteriliyor.",
                    Toast.LENGTH_LONG
                ).show()
                viewModel.handleIntent(HomeIntent.LoadLastOrDefault)
            }
        }
    }
    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentHomeBinding.inflate(inflater, container, false)
        fusedLocationClient = LocationServices.getFusedLocationProviderClient(requireActivity())
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        setupSearchHistory()
        setupObservers()
        setupListeners()
        checkLocationPermission()
    }

    private fun setupSearchHistory() {
        // SharedPreferences'tan geçmişi yükle
        val prefs = requireContext().getSharedPreferences("weather_prefs", Context.MODE_PRIVATE)
        val savedHistory = prefs.getStringSet("search_history", emptySet()) ?: emptySet()
        searchHistory.addAll(savedHistory)

        // AutoCompleteTextView için adapter
        searchAdapter = ArrayAdapter(
            requireContext(),
            android.R.layout.simple_dropdown_item_1line,
            searchHistory
        )
        binding.searchEditText.setAdapter(searchAdapter)
        binding.searchEditText.threshold = 1 // 1 karakter yazınca öneri göster
    }

    private fun saveSearchHistory(city: String) {
        if (!searchHistory.contains(city)) {
            searchHistory.add(0, city) // Başa ekle
            if (searchHistory.size > 10) {
                searchHistory.removeAt(searchHistory.size - 1) // Max 10 geçmiş
            }
            searchAdapter.clear()
            searchAdapter.addAll(searchHistory)
            searchAdapter.notifyDataSetChanged()

            // SharedPreferences'a kaydet
            val prefs = requireContext().getSharedPreferences("weather_prefs", Context.MODE_PRIVATE)
            prefs.edit().putStringSet("search_history", searchHistory.toSet()).apply()
        }
    }

    private fun setupObservers() {
        viewLifecycleOwner.lifecycleScope.launch {
            viewModel.state.collect { state ->
                binding.progressBar.isVisible = state.isLoading

                state.weather?.let { weather ->
                    binding.cityNameText.text = weather.name
                    binding.temperatureText.text = "${weather.main.temp.toInt()}°C"
                    binding.descriptionText.text = weather.weather.firstOrNull()?.description ?: ""
                    binding.humidityText.text = "${weather.main.humidity}%"
                    binding.windText.text = "${weather.wind.speed.toInt()} km/h"

                    weather.weather.firstOrNull()?.icon?.let { icon ->
                        val iconUrl = "https://openweathermap.org/img/wn/${icon}@2x.png"
                        binding.weatherIcon.load(iconUrl) {
                            crossfade(true)
                        }
                    }

                    currentLat = weather.coord.lat
                    currentLon = weather.coord.lon
                }

                state.error?.let { error ->
                    val errorMessage = when {
                        error.contains("404") -> "❌ Şehir bulunamadı! Lütfen şehir adını kontrol edin."
                        error.contains("401") -> "❌ API Key hatası!"
                        error.contains("network") || error.contains("Unable") -> "❌ İnternet bağlantısı yok!"
                        else -> "❌ Hata: $error"
                    }
                    Toast.makeText(context, errorMessage, Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    private fun setupListeners() {
        binding.searchEditText.setOnEditorActionListener { v, actionId, _ ->
            if (actionId == EditorInfo.IME_ACTION_SEARCH) {
                val city = v.text.toString().trim()
                if (city.isNotEmpty()) {
                    saveSearchHistory(city) // Geçmişe ekle
                    viewModel.handleIntent(HomeIntent.SearchCity(city))
                    hideKeyboard()
                }
                true
            } else false
        }

        // Arama kutusuna tıklayınca geçmişi göster
        binding.searchEditText.setOnClickListener {
            if (searchHistory.isNotEmpty()) {
                binding.searchEditText.showDropDown()
            }
        }

        // Geçmişten seçilince
        binding.searchEditText.setOnItemClickListener { _, _, position, _ ->
            val selectedCity = searchAdapter.getItem(position) ?: return@setOnItemClickListener
            viewModel.handleIntent(HomeIntent.SearchCity(selectedCity))
            hideKeyboard()
        }

        // Forecast butonu
        binding.forecastButton.setOnClickListener {
            val fragment = ForecastFragment()
            val bundle = Bundle().apply {
                putDouble("lat", currentLat)
                putDouble("lon", currentLon)
            }
            fragment.arguments = bundle

            parentFragmentManager.beginTransaction()
                .replace(R.id.container, fragment)
                .addToBackStack(null)
                .commit()
        }
    }

    private fun checkLocationPermission() {
        if (ActivityCompat.checkSelfPermission(
                requireContext(),
                Manifest.permission.ACCESS_FINE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED
        ) {
            getCurrentLocation()
        } else {
            // İzin iste
            locationPermissionRequest.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                )
            )
        }
    }

    @SuppressLint("MissingPermission")
    private fun getCurrentLocation() {
        fusedLocationClient.lastLocation
            .addOnSuccessListener { location ->
                if (location != null) {
                    currentLat = location.latitude
                    currentLon = location.longitude
                    viewModel.handleIntent(
                        HomeIntent.LoadWeatherByLocation(currentLat, currentLon)
                    )
                } else {
                    // Konum null → taze konum iste
                    requestFreshLocation()
                }
            }
            .addOnFailureListener {
                // Konum alınamadı → son konum veya rastgele başkent
                viewModel.handleIntent(HomeIntent.LoadLastOrDefault)
            }

    }

    @SuppressLint("MissingPermission")
    private fun requestFreshLocation() {
        val locationRequest = com.google.android.gms.location.LocationRequest.Builder(
            com.google.android.gms.location.Priority.PRIORITY_HIGH_ACCURACY, 5000
        ).setMaxUpdates(1).build()

        fusedLocationClient.requestLocationUpdates(
            locationRequest,
            object : com.google.android.gms.location.LocationCallback() {
                override fun onLocationResult(result: com.google.android.gms.location.LocationResult) {
                    val location = result.lastLocation
                    if (location != null) {
                        currentLat = location.latitude
                        currentLon = location.longitude
                        viewModel.handleIntent(
                            HomeIntent.LoadWeatherByLocation(currentLat, currentLon)
                        )
                    } else {
                        // Taze konum da alınamadı → son konum veya başkent
                        viewModel.handleIntent(HomeIntent.LoadLastOrDefault)
                    }
                    fusedLocationClient.removeLocationUpdates(this)
                }
            },
            android.os.Looper.getMainLooper()
        )
    }

    private fun hideKeyboard() {
        val imm = requireContext().getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager
        imm.hideSoftInputFromWindow(binding.searchEditText.windowToken, 0)
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}