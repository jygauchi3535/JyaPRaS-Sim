/*
 * JyaPRaS-Sim
 * Developed by Prof. Dr. Bishnu Prasad Gautam
 * Department of Applied Information Engineering, Faculty of Engineering, Suwa University of Science, Nagano, Japan
 * Project: Jyaguchi Research Ecosystem
 * https://github.com/jygauchi3535/JyaPRaS-Sim
 */
package org.jyapras.studio;
import javafx.concurrent.Task;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.stage.*;
import java.nio.file.*;
import org.jyapras.sim.electrical.*;
/** Snapshot-only advanced experiments. */
final class AdvancedOptimizationPane {
 static void open(Window owner,ElectricalExperiments.Input input){
  var dialog=new Dialog<ButtonType>();dialog.initOwner(owner);dialog.setTitle("Advanced optimization");dialog.getDialogPane().getButtonTypes().add(ButtonType.CLOSE);
  var mode=new ComboBox<String>();mode.getItems().addAll("priority","renewable","budget","dispatch");mode.setValue("priority");
  var weights=new TextArea(String.join("\n",input.requests().stream().map(r->r.load()+",1").toList()));weights.setPrefRowCount(3);
  var values=new TextArea();values.setPrefRowCount(3);var hint=new Label();hint.setWrapText(true);
  Runnable update=()->{String m=mode.getValue();weights.setDisable(!m.equals("priority")&&!m.equals("dispatch"));values.setDisable(m.equals("priority"));values.setText(switch(m){case "renewable"->"0,30,80,110";case "budget"->"75,100,125";case "dispatch"->"0.5,1,1\n0.5,0,1\n0.5,0.5,1.2";default->"";});hint.setText(switch(m){case "priority"->"Maximize admitted priority weight, then count, delivered power, loss bound and solar contribution.";case "renewable"->"Comma-separated minimum solar delivered W; maximize delivered power then minimize linear loss bound. Not an exact Pareto frontier.";case "budget"->"Comma-separated active conductor budget percentages; GP on greedy fixed routes, then nonlinear replay.";default->"One row per independent slot: hours, solar capacity multiplier (0–1), demand multiplier (>0). No inter-slot storage or energy budget.";});};mode.setOnAction(e->update.run());update.run();
  var result=new TextArea();result.setEditable(false);result.setPrefRowCount(12);var info=new Label("Ready; original infrastructure unchanged.");info.setWrapText(true);var run=new Button("Run advanced optimization");var export=new Button("Export CSV");export.setDisable(true);var latest=new java.util.concurrent.atomic.AtomicReference<Path>();
  run.setOnAction(e->{try{String m=mode.getValue(),v=values.getText();var w=AdvancedOptimization.parseWeights(weights.isDisabled()?"":weights.getText(),input);run.setDisable(true);mode.setDisable(true);export.setDisable(true);result.clear();info.setText("Running snapshot optimization...");Task<Path> task=new Task<>(){protected Path call()throws Exception{return AdvancedOptimization.run(Path.of(System.getProperty("jyapras.projectRoot")),input,m,v,w);}};task.setOnSucceeded(x->{run.setDisable(false);mode.setDisable(false);try{latest.set(task.getValue());result.setText(Files.readString(task.getValue()));info.setText("Evidence: "+task.getValue().getParent());export.setDisable(false);}catch(Exception ex){info.setText(ex.toString());}});task.setOnFailed(x->{run.setDisable(false);mode.setDisable(false);info.setText("Failed: "+task.getException());});var t=new Thread(task,"jyapras-advanced");t.setDaemon(true);t.start();}catch(Exception ex){info.setText(ex.getMessage());}});
  export.setOnAction(e->{var chooser=new FileChooser();chooser.setInitialFileName("advanced-summary.csv");var f=chooser.showSaveDialog(owner);if(f!=null)try{Files.copy(latest.get(),f.toPath());info.setText("Exported: "+f);}catch(Exception ex){info.setText(ex.getMessage());}});
  var body=new VBox(8,new Label("Mode"),mode,hint,new Label("Priority weights: load ID,weight (default 1)"),weights,new Label("Parameters"),values,new HBox(8,run,export),info,result);body.setPadding(new javafx.geometry.Insets(10));dialog.getDialogPane().setContent(body);dialog.getDialogPane().setPrefWidth(800);dialog.setResizable(true);dialog.show();
 }
}
