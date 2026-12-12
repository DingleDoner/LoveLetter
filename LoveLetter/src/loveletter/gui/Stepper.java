package loveletter.gui;

import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.Dimension;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;

/** A "- 3 +" control for choosing a whole number in a range. */
public class Stepper extends JPanel {
    private final int min;
    private final int max;
    private final JLabel valueLabel = new JLabel("", SwingConstants.CENTER);
    private int value;
    private Runnable onChange = () -> { };

    public Stepper(int min, int max, int value) {
        super(new FlowLayout(FlowLayout.CENTER, 8, 0));
        this.min = min;
        this.max = max;
        this.value = value;
        setOpaque(false);
        PillButton minus = new PillButton("\u2212", PillButton.Style.SECONDARY);
        PillButton plus = new PillButton("+", PillButton.Style.SECONDARY);
        minus.setMinWidth(46);
        plus.setMinWidth(46);
        minus.addActionListener(e -> setValue(this.value - 1, true));
        plus.addActionListener(e -> setValue(this.value + 1, true));
        valueLabel.setFont(Theme.ui(Font.BOLD, 20f));
        valueLabel.setForeground(Theme.GOLD_LIGHT);
        valueLabel.setPreferredSize(new Dimension(40, 30));
        add(minus);
        add(valueLabel);
        add(plus);
        setValue(value, false);
    }

    public int getValue() { return value; }

    public void setOnChange(Runnable onChange) { this.onChange = onChange; }

    public void setValue(int newValue, boolean notify) {
        value = Math.max(min, Math.min(max, newValue));
        valueLabel.setText(String.valueOf(value));
        if (notify) onChange.run();
    }
}
