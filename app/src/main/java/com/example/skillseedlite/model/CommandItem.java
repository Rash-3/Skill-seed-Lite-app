package com.example.skillseedlite.model;

public class CommandItem {
    private int iconResId;
    private String title;

    public CommandItem(int iconResId, String title) {
        this.iconResId = iconResId;
        this.title = title;
    }

    public int getIconResId() {
        return iconResId;
    }

    public String getTitle() {
        return title;
    }
}
