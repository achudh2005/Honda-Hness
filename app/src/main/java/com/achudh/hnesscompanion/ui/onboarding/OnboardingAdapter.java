package com.achudh.hnesscompanion.ui.onboarding;

import android.view.LayoutInflater;
import android.view.ViewGroup;

import androidx.annotation.DrawableRes;
import androidx.annotation.NonNull;
import androidx.annotation.StringRes;
import androidx.recyclerview.widget.RecyclerView;

import com.achudh.hnesscompanion.databinding.ItemOnboardingPageBinding;

import java.util.List;

public class OnboardingAdapter extends RecyclerView.Adapter<OnboardingAdapter.PageViewHolder> {

    public static final class PageItem {
        @DrawableRes public final int iconRes;
        @StringRes public final int titleRes;
        @StringRes public final int descRes;

        public PageItem(@DrawableRes int iconRes, @StringRes int titleRes, @StringRes int descRes) {
            this.iconRes = iconRes;
            this.titleRes = titleRes;
            this.descRes = descRes;
        }
    }

    private final List<PageItem> pages;

    public OnboardingAdapter(List<PageItem> pages) {
        this.pages = pages;
    }

    @NonNull
    @Override
    public PageViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        ItemOnboardingPageBinding binding = ItemOnboardingPageBinding.inflate(
                LayoutInflater.from(parent.getContext()), parent, false);
        return new PageViewHolder(binding);
    }

    @Override
    public void onBindViewHolder(@NonNull PageViewHolder holder, int position) {
        PageItem item = pages.get(position);
        holder.binding.ivIcon.setImageResource(item.iconRes);
        holder.binding.tvTitle.setText(item.titleRes);
        holder.binding.tvDescription.setText(item.descRes);
    }

    @Override
    public int getItemCount() {
        return pages.size();
    }

    static final class PageViewHolder extends RecyclerView.ViewHolder {
        final ItemOnboardingPageBinding binding;

        PageViewHolder(ItemOnboardingPageBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }
    }
}
