/*******************************************************************************
 * Copyright or © or Copr. Institut des Sciences du Mouvement 
 * (CNRS & Aix Marseille Université)
 * 
 * TRACE (Transmission of Real-time Acquisitions over CAN & EIA-485) streams
 * motion capture data (Codamotion or Optitrack), XSens inertial data and time
 * stamps to a real time data acquisition system marketed by ADwin (ADwin Pro I
 * and Gold II), where DOCoMETRe inserts them in its real time process. This
 * software has been created within the Institute of Movement Sciences.
 * 
 * This software is governed by the CeCILL-B license under French law and
 * abiding by the rules of distribution of free software.  You can  use, 
 * modify and/ or redistribute the software under the terms of the CeCILL-B
 * license as circulated by CEA, CNRS and INRIA at the following URL
 * "http://www.cecill.info". 
 * 
 * As a counterpart to the access to the source code and  rights to copy,
 * modify and redistribute granted by the license, users are provided only
 * with a limited warranty  and the software's author,  the holder of the
 * economic rights,  and the successive licensors  have only  limited
 * liability. 
 * 
 * In this respect, the user's attention is drawn to the risks associated
 * with loading,  using,  modifying and/or developing or reproducing the
 * software by the user in light of its specific status of free software,
 * that may mean  that it is complicated to manipulate,  and  that  also
 * therefore means  that it is reserved for developers  and  experienced
 * professionals having in-depth computer knowledge. Users are therefore
 * encouraged to load and test the software's suitability as regards their
 * requirements in conditions enabling the security of their systems and/or 
 * data to be ensured and,  more generally, to use and operate it in the 
 * same conditions as regards security. 
 * 
 * The fact that you are presently reading this means that you have had
 * knowledge of the CeCILL-B license and that you accept its terms.
 * 
 * Contributors:
 *  - Frank Buloup - frank.buloup@univ-amu.fr - initial API and implementation [08/12/2026]
 ******************************************************************************/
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
