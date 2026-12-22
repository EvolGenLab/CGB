
package egps.module.ncov.gui.debug;

import java.awt.Font;
import java.util.ArrayList;
import java.util.List;

import javax.swing.JPanel;

import org.knowm.xchart.XChartPanel;
import org.knowm.xchart.XYChart;
import org.knowm.xchart.XYChartBuilder;
import org.knowm.xchart.XYSeries;
import org.knowm.xchart.XYSeries.XYSeriesRenderStyle;
import org.knowm.xchart.style.Styler.ChartTheme;
import org.knowm.xchart.style.Styler.LegendPosition;

import egps.module.ncov.SarsCov2ViewerController;
import egps.module.ncov.calculator.mutationfreq.MarginDateResult;
import egps.module.ncov.calculator.mutationfreq.MutationFrequencyTooltip;
import egps.module.ncov.calculator.mutationfreq.MutationFrequencyValuesByDate;
import egps.module.ncov.calculator.selection.SelectionCoefficient;

public class ExpAnalysis2 {

	private SarsCov2ViewerController controller;

	public ExpAnalysis2() {
	}

	public ExpAnalysis2(SarsCov2ViewerController controller) {
		this.controller = controller;
	}

	public JPanel getChart() {

		// Create Chart
		XYChart chart = new XYChartBuilder().width(800).height(600).
				theme(ChartTheme.Matlab)
				.build();

		// Customize Chart
		chart.getStyler().setChartTitleFont(new Font(Font.MONOSPACED, Font.BOLD, 24));
		chart.getStyler().setLegendFont(new Font(Font.SERIF, Font.PLAIN, 18));
		chart.getStyler().setLegendPosition(LegendPosition.InsideNW);
		chart.getStyler().setLegendSeriesLineLength(12);
		chart.getStyler().setAxisTitleFont(new Font(Font.SANS_SERIF, Font.ITALIC, 18));
		chart.getStyler().setAxisTickLabelsFont(new Font(Font.SERIF, Font.PLAIN, 20));
		chart.getStyler().setDatePattern("MM/dd");
		//chart.getStyler().setDecimalPattern("#0,000");
		//chart.getStyler().setLocale(Locale.GERMAN);
		
		chart.getStyler().setDefaultSeriesRenderStyle(XYSeriesRenderStyle.Scatter);

		// generates linear data
		List<Integer> xData = new ArrayList<>();
		List<Double> yData = new ArrayList<>();


		MarginDateResult leavesMarginDate = controller.getTreeLayoutProperties().getLeavesMarginDate();
		int numOfLeaves = leavesMarginDate.getLeavesWithoutOutgroup().size();

		MutationFrequencyTooltip mutationFrequencyTooltip = controller.getDataModel().getMutationFrequencyTooltip();
		
		int constrainedFromLocation = controller.getConstrainedFromLocation();
		int constrainedToLocation = controller.getConstrainedToLocation();
		
		System.out.println("Start calculating.  ");
		long statTime = System.currentTimeMillis();
		
		double defaultFrequency = 1.0 / numOfLeaves;
		double numOfGenerations = 6 * 30 / 5.2;
		for (int i = constrainedFromLocation - 1; i < constrainedToLocation; i++) {
			MutationFrequencyValuesByDate ploygonPlotData = mutationFrequencyTooltip.getPloygonPlotData(i);
		
			double[] yAxisValues = ploygonPlotData.getyAxisValues();
			
			
			double pt = yAxisValues[yAxisValues.length - 1];
			double p0 = yAxisValues[0];
			
			
			if (pt == 0 && p0 == 0) {
				continue;
			}
			if (pt == 0) {
				pt = defaultFrequency;
			}
			if (p0 == 0 || p0 == 1) {
				p0 = defaultFrequency;
				// 8782是个特殊值
			}
			
			
			double calulateValue = SelectionCoefficient.calculatRelativeFitness(pt, 1 - pt, p0, 1 - p0, numOfGenerations);
			xData.add(i);
			yData.add(1 - calulateValue);
			//System.out.println(i+"     "+pt+"   "+p0+"   "+calulateValue);
		}
		
		long endTime = System.currentTimeMillis();
		System.out.println("Finish calculating.  "+ (endTime - statTime) / 1000);
		
		// Series
		XYSeries series = chart.addSeries("All leaves data dist.", xData,yData);
//		series.setLineColor(XChartSeriesColors.BLUE);
//		series.setMarkerColor(Color.ORANGE);
//		series.setMarker(SeriesMarkers.CIRCLE);
//		series.setLineStyle(SeriesLines.SOLID);

		JPanel chartPanel = new XChartPanel<XYChart>(chart);
		return chartPanel;
	}

}
