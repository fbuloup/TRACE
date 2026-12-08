package fr.univamu.ism.trace.ui.views;

import java.util.EnumMap;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.eclipse.swt.SWT;
import org.eclipse.swt.layout.GridData;
import org.eclipse.swt.layout.GridLayout;
import org.eclipse.swt.widgets.Button;
import org.eclipse.swt.widgets.Combo;
import org.eclipse.swt.widgets.Composite;
import org.eclipse.swt.widgets.Group;
import org.eclipse.swt.widgets.Label;
import org.eclipse.ui.part.ViewPart;

import fr.univamu.ism.trace.core.configuration.StreamingConfiguration;
import fr.univamu.ism.trace.core.source.SourceKind;
import fr.univamu.ism.trace.core.target.AdwinSystem;
import fr.univamu.ism.trace.core.transport.TransportKind;

/**
 * Choice of the ADwin system, of the link and of the streamed sources. The
 * settings of each source and transport will be added in the next steps.
 */
public class ConfigurationView extends ViewPart {

	public static final String ID = "fr.univamu.ism.trace.ui.views.configuration";

	private Combo adwinSystemCombo;
	private Combo transportCombo;
	private final Map<SourceKind, Button> sourceButtons = new EnumMap<>(SourceKind.class);
	private Label validationLabel;

	@Override
	public void createPartControl(Composite parent) {
		Composite container = new Composite(parent, SWT.NONE);
		container.setLayout(new GridLayout(2, false));

		new Label(container, SWT.NONE).setText("ADwin system :");
		adwinSystemCombo = new Combo(container, SWT.READ_ONLY);
		adwinSystemCombo.setLayoutData(new GridData(SWT.FILL, SWT.CENTER, true, false));
		for (AdwinSystem adwinSystem : AdwinSystem.values()) adwinSystemCombo.add(adwinSystem.name());
		adwinSystemCombo.select(0);
		adwinSystemCombo.addListener(SWT.Selection, event -> {
			updateTransports();
			validate();
		});

		new Label(container, SWT.NONE).setText("Link :");
		transportCombo = new Combo(container, SWT.READ_ONLY);
		transportCombo.setLayoutData(new GridData(SWT.FILL, SWT.CENTER, true, false));
		transportCombo.addListener(SWT.Selection, event -> validate());

		Group sourcesGroup = new Group(container, SWT.NONE);
		sourcesGroup.setText("Sources");
		sourcesGroup.setLayout(new GridLayout(1, false));
		sourcesGroup.setLayoutData(new GridData(SWT.FILL, SWT.TOP, true, false, 2, 1));
		for (SourceKind sourceKind : SourceKind.values()) {
			Button button = new Button(sourcesGroup, SWT.CHECK);
			button.setText(sourceKind.name());
			button.addListener(SWT.Selection, event -> validate());
			sourceButtons.put(sourceKind, button);
		}

		validationLabel = new Label(container, SWT.WRAP);
		validationLabel.setLayoutData(new GridData(SWT.FILL, SWT.TOP, true, false, 2, 1));

		updateTransports();
		validate();
	}

	private AdwinSystem selectedAdwinSystem() {
		return AdwinSystem.valueOf(adwinSystemCombo.getText());
	}

	private void updateTransports() {
		String previous = transportCombo.getText();
		transportCombo.removeAll();
		for (TransportKind transportKind : selectedAdwinSystem().supportedTransports())
			transportCombo.add(transportKind.name());
		int index = transportCombo.indexOf(previous);
		transportCombo.select(index >= 0 ? index : 0);
	}

	private void validate() {
		Set<SourceKind> sources = EnumSet.noneOf(SourceKind.class);
		sourceButtons.forEach((sourceKind, button) -> {
			if (button.getSelection()) sources.add(sourceKind);
		});
		StreamingConfiguration configuration = new StreamingConfiguration(selectedAdwinSystem(),
				TransportKind.valueOf(transportCombo.getText()), sources);
		List<String> problems = configuration.validate();
		validationLabel.setText(problems.isEmpty() ? "Configuration is valid." : String.join("\n", problems));
		validationLabel.getParent().layout(true, true);
	}

	@Override
	public void setFocus() {
		adwinSystemCombo.setFocus();
	}
}
