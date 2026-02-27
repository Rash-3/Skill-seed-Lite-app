package com.example.skillseedlite.adapter;

import android.content.Context;
import android.content.Intent;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.BaseAdapter;
import android.widget.ImageView;

import com.bumptech.glide.Glide;
import com.example.skillseedlite.R;
import com.example.skillseedlite.WorkDetailActivity;
import com.example.skillseedlite.model.WorkModel;

import java.util.List;

public class WorkGridAdapter extends BaseAdapter {

    private final Context context;
    private List<WorkModel> workList;

    public WorkGridAdapter(Context context, List<WorkModel> workList) {
        this.context = context;
        this.workList = workList;
    }

    @Override
    public int getCount() {
        return workList.size();
    }

    @Override
    public Object getItem(int position) {
        return workList.get(position);
    }

    @Override
    public long getItemId(int position) {
        return position;
    }

    @Override
    public View getView(int position, View convertView, ViewGroup parent) {

        if (convertView == null) {
            convertView = LayoutInflater.from(context).inflate(R.layout.item_work, parent, false);
        }

        ImageView ivWorkImage = convertView.findViewById(R.id.ivWorkImage);
        WorkModel work = workList.get(position);

        // Load work image
        try {
            Glide.with(context)
                    .load(work.getImagePath())
                    .placeholder(R.drawable.ic_image_placeholder)
                    .error(R.drawable.ic_image_placeholder)
                    .centerCrop()
                    .into(ivWorkImage);
        } catch (Exception e) {
            ivWorkImage.setImageResource(R.drawable.ic_image_placeholder);
        }

        // Open WorkDetailActivity with correct Firebase path
        convertView.setOnClickListener(v -> {
            Intent intent = new Intent(context, WorkDetailActivity.class);
            intent.putExtra(WorkDetailActivity.EXTRA_WORK_ID, work.getWorkId());
            intent.putExtra(WorkDetailActivity.EXTRA_IMAGE_URL, work.getImagePath());
            intent.putExtra(WorkDetailActivity.EXTRA_DESCRIPTION, work.getDescription());
            intent.putExtra(WorkDetailActivity.EXTRA_JOB_TYPE, work.getJobType());

            intent.putExtra("parentPath", "jobs/" + work.getUserId());
            context.startActivity(intent);
        });

        return convertView;
    }

    public void updateData(List<WorkModel> newWorkList) {
        this.workList = newWorkList;
        notifyDataSetChanged();
    }
}
