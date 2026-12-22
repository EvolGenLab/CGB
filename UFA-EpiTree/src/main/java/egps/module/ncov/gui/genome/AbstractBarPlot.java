package egps.module.ncov.gui.genome;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Font;
import java.text.DecimalFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextArea;
import javax.swing.JToolTip;
import javax.swing.border.EmptyBorder;
import javax.swing.text.View;

import org.knowm.xchart.XChartPanel;
import org.knowm.xchart.XYChart;
import org.knowm.xchart.XYChartBuilder;
import org.knowm.xchart.XYSeries;
import org.knowm.xchart.XYSeries.XYSeriesRenderStyle;
import org.knowm.xchart.style.Styler.ChartTheme;

import egps.common.util.EGPSTimeUtil;
import egps.module.ncov.Ncov2019GenomeMain;
import egps.module.ncov.calculator.mutationfreq.MutationFrequencyTooltip;
import egps.module.ncov.calculator.mutationfreq.MutationFrequencyValuesByDate;

public abstract class AbstractBarPlot extends AbstractTrack {
	DecimalFormat decimalFormat = new DecimalFormat("0.0000");
	public AbstractBarPlot(Ncov2019GenomeMain genomeMain) {
		super(genomeMain);
	}

	public MutationFrequencyValuesByDate ploygonPlotData;

	@Override
	public boolean contains(int x, int y) {
		if (super.contains(x, y)) {
			if (shape instanceof Ncov2019GenomeBarJShap) {
				return true;
			}
		}
		return false;
	}

	@Override
	public JToolTip createToolTip() {
		MutationFrequencyTooltip mutationFrequencyTooltip = dataModel.getMutationFrequencyTooltip();
		if (mutationFrequencyTooltip == null) {
			JToolTip tip = new BlankToolTip();
//			Dimension preferredSize = tip.getPreferredSize();
//			preferredSize.setSize(220, 60);
//			tip.setPreferredSize(preferredSize);
//			tip.setComponent(this);

//			JToolTip tip = new JToolTip();
			List<Double> frequencyList = dataModel.getCharScore();
			int pos = ((Ncov2019GenomeBarJShap) shape).getPos();
			StringBuilder s = new StringBuilder();
			s.append("Frequency:").append(decimalFormat.format(frequencyList.get(pos - 1))).append("\n");
			s.append("Position:").append(pos);

			JTextArea jLabel = new JTextArea(s.toString());
			tip.add(jLabel, BorderLayout.CENTER);

			Dimension preferredSize = tip.getPreferredSize();
			preferredSize.setSize(220, 60);
			tip.setPreferredSize(preferredSize);

			return tip;
		}
		JToolTip tip = new BarPlotToolTip();
		return tip;
	}

	/**
	 * 
	 * 为mutation frequency bar定制的tooltip，除了信息还显示折线图
	 * 
	 * @title BarPlotToolTip
	 * @createdDate
	 * @lastModifiedDate 2020-10-10 19:58
	 * @author
	 *
	 */
	class BarPlotToolTip extends JToolTip {
		int infoPanelHeight;
		int submitterPanelHeight;
		String templateHeader = "<html><body font size='5'>";
		String templateFooter = "</body></html>";

		public BarPlotToolTip() {
			int innerPictureWidth = 500;
			int innerPictureHeight = 300;
			int pos = ((Ncov2019GenomeBarJShap) shape).getPos();
			MutationFrequencyTooltip mutationFrequencyTooltip = dataModel.getMutationFrequencyTooltip();
			ploygonPlotData = mutationFrequencyTooltip.getPloygonPlotData(pos);

			if (ploygonPlotData != null) {
				// https://knowm.org/open-source/xchart/xchart-example-code/
				// https://github.com/knowm/XChart
				setBackground(Color.white);
				// setBorder(new EmptyBorder(20, 15, 15, 20));
				// setBorder(BorderFactory.createEtchedBorder(Color.blue, Color.yellow));
				setBorder(BorderFactory.createCompoundBorder(BorderFactory.createEtchedBorder(Color.blue, Color.yellow),
						new EmptyBorder(20, 15, 15, 20)));
				setLayout(new BorderLayout());

				// Create Chart
				final XYChart chart = new XYChartBuilder().width(innerPictureWidth).height(innerPictureHeight)
						.title("Derived allele (" + pos
								+ mutationFrequencyTooltip.getAllMutationTypesForOnePosition(pos) + ") freq trajectory")
						.theme(ChartTheme.Matlab).xAxisTitle("Month/Year").yAxisTitle("Frequency").build();
				// Customize Chart
				chart.getStyler().setLegendVisible(false);
				// chart.getStyler().setLegendPosition(LegendPosition.InsideNW);
				// 设置点大小
				chart.getStyler().setMarkerSize(1);
				chart.getStyler().setDefaultSeriesRenderStyle(XYSeriesRenderStyle.Area);
				chart.getStyler().setDatePattern("MM/yy");
				chart.getStyler().setAxisTickLabelsFont(new Font(Font.SERIF, Font.PLAIN, 11));
//				 chart.getStyler().setDecimalPattern("#0.000");

				// Series
				double[] yAxisValues = ploygonPlotData.getyAxisValues();

				// 设置tooltip的折线图的y坐标的数量级跟着数值走-yjn
				double ymax = 0;
				for (int i = 0; i < yAxisValues.length; i++) {
					if (yAxisValues[i] > ymax) {
						ymax = yAxisValues[i];
					}
				}
				int index = (int) Math.ceil(Math.log10(ymax));
				if (ymax > Math.pow(10, index) / 2) {
					chart.getStyler().setYAxisMax(Math.pow(10, index));
				} else {
					chart.getStyler().setYAxisMax(Math.pow(10, index) / 2);
				}
				chart.getStyler().setYAxisMin(0.0);
				//
				// --------------------------
				// 绘制tooltip的折线图
				// ------------------------------
				// 获取横坐标
				List<Date> yearMouthDate4LinePlot = EGPSTimeUtil
						.localDateList2dateList(mutationFrequencyTooltip.getYearMouthDate4LinePlot());

				// 获取纵坐标
				List<Double> yAxisValuesList = new ArrayList<Double>();
				for (Double double1 : yAxisValues) {
					yAxisValuesList.add(double1);
				}

				// System.out.println(Arrays.toString( ploygonPlotData.getxAxisName() ));
				XYSeries series = chart.addSeries("position: " + pos,
						yearMouthDate4LinePlot.subList(0, yAxisValues.length), yAxisValuesList);
//            		series.setLineColor(XChartSeriesColors.BLUE);
//            	    series.setMarkerColor(Color.ORANGE);
//            	    series.setMarker(SeriesMarkers.CIRCLE);
//            	    series.setLineStyle(SeriesLines.SOLID);

				// 加入生成的图表，放在中间
				JPanel chartPanel = new XChartPanel<XYChart>(chart);
				add(chartPanel, BorderLayout.CENTER);

//              ====使长输入字符串，自动换行
				int maxWidth = 600; // 限制的宽度
				// 加入顶部的突变信息，放在顶部
				JPanel infoPanel = new JPanel();
				infoPanel.setBackground(null);
				String mutInfo = templateHeader + mutationFrequencyTooltip.getTooltipMutInfo(pos) + templateFooter;
				JLabel mutInfoJLabel = new JLabel(mutInfo);
				javax.swing.text.View vMutInfo = javax.swing.plaf.basic.BasicHTML.createHTMLView(mutInfoJLabel,
						mutInfoJLabel.getText());
				vMutInfo.setSize(maxWidth, Integer.MAX_VALUE);
				infoPanelHeight = (int) vMutInfo.getMinimumSpan(View.Y_AXIS); // 这是取得的高度
				mutInfoJLabel.setPreferredSize(new Dimension(maxWidth, infoPanelHeight));
				infoPanel.add(mutInfoJLabel);
				add(infoPanel, BorderLayout.NORTH);

//				====
				// 加入底部的提交者信息
				// 目前注释掉，不再提供
//				JPanel submitterPanel = new JPanel();
//				submitterPanel.setBackground(null);
//				String submitter = templateHeader + mutationFrequencyTooltip.getTooltipSubmitterInfo(pos)
//						+ templateFooter;
//				JLabel submitterJLabel = new JLabel(submitter);
//				javax.swing.text.View vsubmitter = javax.swing.plaf.basic.BasicHTML.createHTMLView(submitterJLabel,
//						submitterJLabel.getText());
//				vsubmitter.setSize(maxWidth, Integer.MAX_VALUE);
//				submitterPanelHeight = (int) vsubmitter.getMinimumSpan(View.Y_AXIS); // 这是取得的高度
//				submitterJLabel.setPreferredSize(new Dimension(maxWidth, submitterPanelHeight));
//				submitterPanel.add(submitterJLabel);
//				add(submitterPanel, BorderLayout.SOUTH);

			}
		}

		@Override
		public Dimension getPreferredSize() {
			return new Dimension(super.getPreferredSize().width + 600, submitterPanelHeight + infoPanelHeight + 400);
		}

		@Override
		public Dimension getMaximumSize() {
			return new Dimension(super.getPreferredSize().width + 600, submitterPanelHeight + infoPanelHeight + 400);
		}
	}
	
	 class BlankToolTip extends JToolTip{
		private static final long serialVersionUID = 1L;
		
		public BlankToolTip() {
			setBackground(Color.white);
			
			setLayout(new BorderLayout());
			JLabel jLabel = new JLabel("The feature will coming soon...");
			add(jLabel, BorderLayout.CENTER);
		}
	}
}
