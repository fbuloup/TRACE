package fr.univamu.ism.trace.ui;

import org.eclipse.ui.IPageLayout;
import org.eclipse.ui.IPerspectiveFactory;

import fr.univamu.ism.trace.ui.views.ConfigurationView;
import fr.univamu.ism.trace.ui.views.StatisticsView;

public class StreamingPerspective implements IPerspectiveFactory {

	public static final String ID = "fr.univamu.ism.trace.ui.streamingPerspective";

	@Override
	public void createInitialLayout(IPageLayout layout) {
		layout.setEditorAreaVisible(false);
		String editorArea = layout.getEditorArea();
		layout.addView(ConfigurationView.ID, IPageLayout.LEFT, 0.45f, editorArea);
		layout.addView(StatisticsView.ID, IPageLayout.RIGHT, 0.55f, ConfigurationView.ID);
	}
}
