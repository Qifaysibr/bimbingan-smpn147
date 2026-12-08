package com.smpn147.bimbingan.ui;

import java.awt.LayoutManager;

/** Card putih dengan border tipis dan sudut membulat. */
public class CardPanel extends RoundedPanel {

    public CardPanel() {
        this(null);
    }

    public CardPanel(LayoutManager layout) {
        super(layout);
        setFillColor(Theme.CARD);
        setBorderColor(Theme.BORDER);
        setArc(12);
    }
}
