package egps.module.ncov.gui.colorscheme;

import java.awt.BorderLayout;
import java.awt.Font;
import java.util.List;

import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.border.EmptyBorder;

import egps.SarsCov2Icons;
import egps.module.ncov.SarsCov2ViewerController;
import egps.module.ncov.model.entity.AgeEntity;
import egps.module.ncov.model.entity.AgesEntity;
import egps.module.ncov.util.Colors;
import egps.module.ncov.util.render.PatientAgeRender;

public class ContentPanelAge extends BaseContentPanel {

	private JPanel contentPanel;
	private AgesEntity ageEntities;
	private SarsCov2ViewerController controller;
	private JButton btnDecrease;
	private JButton btnIncrease;

	/**
	 * Create the panel.
	 */
	public ContentPanelAge(AgesEntity ageEntities, SarsCov2ViewerController controller) {
		setLayout(new BorderLayout(0, 0));

		Font globalFont = SarsCov2ViewerController.getGlobalFont();

		JScrollPane scrollPane = new JScrollPane();
		add(scrollPane, BorderLayout.CENTER);

		JPanel topPanel = new JPanel();
		topPanel.setBorder(new EmptyBorder(0, 15, 0, 15));
		topPanel.setLayout(new BoxLayout(topPanel, BoxLayout.X_AXIS));
		btnIncrease = new JButton("");
		btnIncrease.addActionListener(e -> {
			
			List<AgeEntity> list = ageEntities.obatainEntities();
			
			AgeElement ageElement = new AgeElement();
			AgeEntity ageEntity = new AgeEntity();
			double to = list.get(list.size() - 2).getTo();
			ageEntity.setFrom(to);
			ageEntity.setTo(to + 10);
			String det = Colors.getDefaultBetterColorHexString();
			ageEntity.setCurrentColorHexString(det);
			ageEntity.setDefaultColorHexString(det);
			ageElement.initialize(ageEntity, true, true);
			contentPanel.add(ageElement, contentPanel.getComponentCount() - 1);

			
			list.add(list.size() - 1, ageEntity);

			scrollPane.updateUI();
			dealWithEnable(list);
		});
		btnIncrease.setToolTipText("Add a record !");
		btnIncrease.setIcon(SarsCov2Icons.get("increase.png"));
		topPanel.add(btnIncrease);

		btnDecrease = new JButton("");
		btnDecrease.setToolTipText("Reduce a record !");
		btnDecrease.setIcon(SarsCov2Icons.get("Decrease.png"));
		topPanel.add(btnDecrease);
		btnDecrease.addActionListener(e -> {

			contentPanel.remove(contentPanel.getComponentCount() - 2);
			List<AgeEntity> list = ageEntities.obatainEntities();
			list.remove(list.size() - 2);
			scrollPane.updateUI();

			dealWithEnable(list);
		});

		topPanel.add(Box.createHorizontalGlue());
		JButton jButton = new JButton("Set to default color");
		jButton.addActionListener(e -> {
			
			contentPanel.removeAll();
			List<AgeEntity> obatainEntities = ageEntities.obatainDefaultAgeEntities();
			int size = obatainEntities.size();
			for (int i = 0; i < size; i++) {
				AgeEntity ageEntity = obatainEntities.get(i);

				AgeElement ageElement = new AgeElement();

				if (i == 0) {
					ageElement.initialize(ageEntity, false, true);
				} else if (i == size - 1) {
					ageElement.initialize(ageEntity, true, false);
				} else {
					ageElement.initialize(ageEntity, true, true);
				}

				contentPanel.add(ageElement);
			}
			
			scrollPane.updateUI();
		});
		jButton.setFont(globalFont);
		topPanel.add(jButton);

		add(topPanel, BorderLayout.NORTH);

		contentPanel = new JPanel();
		contentPanel.setBorder(new EmptyBorder(15, 15, 15, 15));
		scrollPane.setViewportView(contentPanel);
		contentPanel.setLayout(new BoxLayout(contentPanel, BoxLayout.Y_AXIS));

		List<AgeEntity> obatainEntities = ageEntities.obatainEntities();
		int size = obatainEntities.size();
		for (int i = 0; i < size; i++) {
			AgeEntity ageEntity = obatainEntities.get(i);

			AgeElement ageElement = new AgeElement();

			if (i == 0) {
				ageElement.initialize(ageEntity, false, true);
			} else if (i == size - 1) {
				ageElement.initialize(ageEntity, true, false);
			} else {
				ageElement.initialize(ageEntity, true, true);
			}

			contentPanel.add(ageElement);
		}

		this.ageEntities = ageEntities;
		this.controller = controller;
	}

	private void dealWithEnable(List<AgeEntity> list) {
		if (list.size() < 3) {
			btnDecrease.setEnabled(false);
			btnIncrease.setEnabled(true);
		} else {
			btnDecrease.setEnabled(true);
			btnIncrease.setEnabled(true);
		}
	}

	@Override
	public void executeRenderProcess() {
		PatientAgeRender patientAgeRender = new PatientAgeRender(ageEntities);
		patientAgeRender.renderNodes(controller.getTreeLayoutProperties().getRoot());
		controller.refreshPhylogeneticTree();

		new Thread(() -> {
			ageEntities.saveEntites();
		}).start();
	}

}
