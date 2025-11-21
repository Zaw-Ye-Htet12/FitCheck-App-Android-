package com.example.fitcheck.ui.progress

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import android.view.ViewGroup
import androidx.core.content.ContextCompat
import androidx.fragment.app.Fragment
import androidx.recyclerview.widget.LinearLayoutManager
import com.example.fitcheck.R
import com.example.fitcheck.databinding.FragmentProgressBinding
import com.github.mikephil.charting.data.Entry
import com.github.mikephil.charting.data.LineData
import com.github.mikephil.charting.data.LineDataSet

class ProgressFragment : Fragment() {

    private var _binding: FragmentProgressBinding? = null
    private val binding get() = _binding!!

    private lateinit var dailyActivitiesAdapter: DailyActivitiesAdapter

    override fun onCreateView(
        inflater: LayoutInflater,
        container: ViewGroup?,
        savedInstanceState: Bundle?
    ): View {
        _binding = FragmentProgressBinding.inflate(inflater, container, false)
        return binding.root
    }

    override fun onViewCreated(view: View, savedInstanceState: Bundle?) {
        super.onViewCreated(view, savedInstanceState)

        setupSummaryCards()
        setupChart()
        setupDailyActivitiesRecycler()
    }

    private fun setupSummaryCards() {
        // Example data, replace with real user data
        binding.caloriesValue.text = "450"
        binding.stepsValue.text = "7500"
        binding.durationValue.text = "60 min"
    }

    private fun setupChart() {
        val entries = ArrayList<Entry>()
        // Sample data points: X = day index, Y = calories burned
        entries.add(Entry(0f, 300f))
        entries.add(Entry(1f, 450f))
        entries.add(Entry(2f, 500f))
        entries.add(Entry(3f, 400f))
        entries.add(Entry(4f, 600f))
        entries.add(Entry(5f, 700f))
        entries.add(Entry(6f, 650f))

        val dataSet = LineDataSet(entries, "Calories Burned")
        dataSet.color = ContextCompat.getColor(requireContext(), R.color.colorPrimary)
        dataSet.valueTextColor = ContextCompat.getColor(requireContext(), R.color.colorPrimaryDark)
        dataSet.lineWidth = 2f
        dataSet.circleRadius = 4f
        dataSet.setCircleColor(ContextCompat.getColor(requireContext(), R.color.colorPrimary))
        dataSet.mode = LineDataSet.Mode.CUBIC_BEZIER

        val lineData = LineData(dataSet)
        binding.progressChart.data = lineData
        binding.progressChart.description.isEnabled = false
        binding.progressChart.invalidate() // refresh chart
    }

    private fun setupDailyActivitiesRecycler() {
        val dailyActivities = listOf(
            DailyActivity("Running", "2 km • 120 kcal", "Yesterday", R.drawable.speed),
            DailyActivity("Cycling", "5 km • 200 kcal", "Yesterday", R.drawable.bicycle),
            DailyActivity("Walking", "3 km • 100 kcal", "Today", R.drawable.walk)
        )

        dailyActivitiesAdapter = DailyActivitiesAdapter(dailyActivities)
        binding.dailyActivitiesRecycler.layoutManager = LinearLayoutManager(requireContext())
        binding.dailyActivitiesRecycler.adapter = dailyActivitiesAdapter
    }

    override fun onDestroyView() {
        super.onDestroyView()
        _binding = null
    }
}
