package com.abach42.superhero.ai;

public record Query(String task, int quantity) {

    /**
     * Same task with more candidates than requested, so ranking or the LLM can choose.
     */
    public Query oversample(double factor) {
        return new Query(task, (int) Math.round(quantity * factor));
    }
}
