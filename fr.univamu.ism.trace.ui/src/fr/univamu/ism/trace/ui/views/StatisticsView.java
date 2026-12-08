package fr.univamu.ism.trace.ui.views;

import org.eclipse.swt.SWT;
import org.eclipse.swt.layout.FillLayout;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Label;
import org.eclipse.ui.part.ViewPart;

/**
 * Live counters of the stream (messages sent and lost per source, link load,
 * output buffer). Filled in the next steps.
 */
public class StatisticsView extends ViewPart {

	public static final String ID = "fr.univamu.ism.trace.ui.views.statistics";

	private Label label;

	@Override
	public void createPartControl(Composite parent) {
		parent.setLayout(new FillLayout());
		label = new Label(parent, SWT.WRAP);
		label.setText("Streaming is stopped.");
	}

	@Override
	public void setFocus() {
		label.setFocus();
	}
}
