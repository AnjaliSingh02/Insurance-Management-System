package com.insurex.ui;

/** Implemented by screens that must reload their data when the user opens their tab. */
public interface Refreshable {
    void refresh();
}
