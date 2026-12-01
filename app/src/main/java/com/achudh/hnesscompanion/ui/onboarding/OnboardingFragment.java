package com.achudh.hnesscompanion.ui.onboarding;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.navigation.Navigation;
import androidx.viewpager2.widget.ViewPager2;

import com.achudh.hnesscompanion.R;
import com.achudh.hnesscompanion.data.repository.SettingsRepository;
import com.achudh.hnesscompanion.databinding.FragmentOnboardingBinding;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;

public class OnboardingFragment extends Fragment {

    private FragmentOnboardingBinding binding;
    private SettingsRepository settingsRepository;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentOnboardingBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);
        settingsRepository = new SettingsRepository(requireContext());

        List<OnboardingAdapter.PageItem> pages = Arrays.asList(
                new OnboardingAdapter.PageItem(R.drawable.ic_music, R.string.onboarding_title_1, R.string.onboarding_desc_1),
                new OnboardingAdapter.PageItem(R.drawable.ic_navigate, R.string.onboarding_title_2, R.string.onboarding_desc_2),
                new OnboardingAdapter.PageItem(R.drawable.ic_motorcycle, R.string.onboarding_title_3, R.string.onboarding_desc_3),
                new OnboardingAdapter.PageItem(R.drawable.ic_shield, R.string.onboarding_title_4, R.string.onboarding_desc_4)
        );

        OnboardingAdapter adapter = new OnboardingAdapter(pages);
        binding.viewPager.setAdapter(adapter);

        updateIndicator(0, pages.size());

        binding.viewPager.registerOnPageChangeCallback(new ViewPager2.OnPageChangeCallback() {
            @Override
            public void onPageSelected(int position) {
                updateIndicator(position, pages.size());
                boolean isLast = position == pages.size() - 1;
                binding.btnNext.setText(isLast ? R.string.onboarding_get_started : R.string.onboarding_next);
            }
        });

        binding.btnSkip.setOnClickListener(v -> finishOnboarding(v, false));

        binding.btnNext.setOnClickListener(v -> {
            int current = binding.viewPager.getCurrentItem();
            if (current < pages.size() - 1) {
                binding.viewPager.setCurrentItem(current + 1, true);
            } else {
                finishOnboarding(v, true);
            }
        });
    }

    private void updateIndicator(int position, int total) {
        binding.tvPageIndicator.setText(String.format(Locale.getDefault(), "%d / %d", position + 1, total));
    }

    private void finishOnboarding(View v, boolean goToPermissions) {
        settingsRepository.setOnboardingCompleted(true);
        if (goToPermissions) {
            Navigation.findNavController(v).navigate(R.id.action_onboarding_to_permissions);
        } else {
            Navigation.findNavController(v).navigate(R.id.action_onboarding_to_home);
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
