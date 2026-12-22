package egps.module.ncov.gui.filter;

/**
 * Copyright (c) 2019 Chinese Academy of Sciences. All rights reserved.
 *
 * @author mhl
 * @ClassName NcovLeftBoundedRangeModel
 * @Date Created on:2020-04-11 13:49
 */
public interface NcovLeftBoundedRangeModel {
    int getMinimum();

    /**
     * Sets the model's minimum to <I>newMinimum</I>. The other three properties may
     * be changed as well, to ensure that:
     *
     * <pre>
     * minimum &lt;= value &lt;= value + extent &lt;= maximum
     * </pre>
     * <p>
     * Notifies any listeners if the model changes.
     *
     * @param newMinimum the model's new minimum
     * @see #getMinimum
     */
    void setMinimum(int newMinimum);

    /**
     * Returns the model's maximum. Note that the upper limit on the model's value
     * is (maximum - extent).
     *
     * @return the value of the maximum property.
     * @see #setMaximum
     */
    int getMaximum();

    /**
     * Sets the model's maximum to <I>newMaximum</I>. The other three properties may
     * be changed as well, to ensure that
     *
     * <pre>
     * minimum &lt;= value &lt;= value + extent &lt;= maximum
     * </pre>
     * <p>
     * Notifies any listeners if the model changes.
     *
     * @param newMaximum the model's new maximum
     * @see #getMaximum
     */
    void setMaximum(int newMaximum);

    int getStartValue();

    int getEndValue();

    void setStartValue(int startValue);

    void setEndValue(int endValue);

}
