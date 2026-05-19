package com.universe.api;

import com.google.gson.annotations.SerializedName;

public class HuggingFaceResponse {
    @SerializedName("label")
    private String label;
    @SerializedName("score")
    private double score;

    public String getLabel() {
        return label;
    }

    public double getScore() {
        return score;
    }
}
