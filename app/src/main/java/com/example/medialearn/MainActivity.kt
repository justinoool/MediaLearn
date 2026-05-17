package com.example.medialearn

import android.os.Bundle
import android.view.LayoutInflater
import android.view.View
import androidx.appcompat.app.AppCompatActivity
import androidx.core.graphics.Insets
import androidx.core.view.ViewCompat
import androidx.core.view.WindowInsetsCompat
import com.example.medialearn.data.LearningTopicRepositoryImpl
import com.example.medialearn.databinding.ActivityMainBinding
import com.example.medialearn.databinding.ItemLearningTopicBinding
import com.example.medialearn.domain.model.LearningTopic
import com.example.medialearn.domain.model.LearningTopicStatus
import com.example.medialearn.domain.usecase.GetLearningTopicsUseCase
import com.example.medialearn.presentation.home.LearningTopicNavigator

class MainActivity : AppCompatActivity() {
    private lateinit var binding: ActivityMainBinding
    private val getLearningTopicsUseCase = GetLearningTopicsUseCase(LearningTopicRepositoryImpl())
    private val navigator by lazy { LearningTopicNavigator(this) }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityMainBinding.inflate(layoutInflater)
        setContentView(binding.root)
        applySystemBars()
        renderTopics(getLearningTopicsUseCase())
    }

    private fun applySystemBars() {
        ViewCompat.setOnApplyWindowInsetsListener(binding.main) { view, insets ->
            val systemBars: Insets = insets.getInsets(WindowInsetsCompat.Type.systemBars())
            view.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom)
            insets
        }
    }

    private fun renderTopics(topics: List<LearningTopic>) {
        binding.topicList.removeAllViews()
        topics.forEach { topic ->
            binding.topicList.addView(createTopicView(topic))
        }
    }

    private fun createTopicView(topic: LearningTopic): View {
        val itemBinding = ItemLearningTopicBinding.inflate(
            LayoutInflater.from(this),
            binding.topicList,
            false
        )
        itemBinding.topicTitle.text = topic.title
        itemBinding.topicSummary.text = topic.summary
        itemBinding.topicStatus.text = topic.status.label()
        itemBinding.root.setOnClickListener { navigator.open(topic.id) }
        return itemBinding.root
    }

    private fun LearningTopicStatus.label(): String = when (this) {
        LearningTopicStatus.READY -> "已可学习"
        LearningTopicStatus.NEXT -> "下一阶段"
        LearningTopicStatus.PLANNED -> "计划中"
    }
}
