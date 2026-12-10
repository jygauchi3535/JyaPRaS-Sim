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
import java.util.*;
import org.jyapras.sim.topology.OptimizationRunner;
final class OptimizationPane extends VBox {
 private final Label status=new Label("Built-in research workloads; active canvas is not modified.");
 private final TextArea results=new TextArea();
 private final Button greedy=new Button("Greedy"),milp=new Button("MILP"),gp=new Button("GP"),hybrid=new Button("Hybrid"),compare=new Button("Compare"),random=new Button("Randomized"),export=new Button("Export CSV");
 private Path latest;
 OptimizationPane(Window owner){this(owner,null,null,null);}
 OptimizationPane(Window owner,Runnable sensitivity,Runnable ablation,java.util.function.Consumer<String> live){super(5);setPadding(new javafx.geometry.Insets(5));results.setEditable(false);results.setPrefRowCount(5);results.setStyle("-fx-font-family: monospace;");
  hybrid.setDisable(live==null);hybrid.setTooltip(new Tooltip(live==null?"Cable-aware workspace only":"Sequential MILP + GP, not joint optimum"));export.setDisable(true);
  greedy.setOnAction(e->run("greedy"));milp.setOnAction(e->{if(live==null)run("milp");else live.accept("milp");});gp.setOnAction(e->{if(live==null)run("gp");else live.accept("gp");});if(live!=null){hybrid.setOnAction(e->live.accept("hybrid"));status.setText("MILP / Path MILP / GP / Hybrid: active snapshot, verified plan can be applied. Greedy / Compare / Randomized: built-in fixtures.");milp.setTooltip(new Tooltip("Live bounded configuration MILP"));gp.setTooltip(new Tooltip("Live fixed-current numerical GP"));}compare.setOnAction(e->run("compare"));random.setOnAction(e->run("random"));
  export.setOnAction(e->{if(latest==null)return;var chooser=new FileChooser();chooser.setInitialFileName("optimization-summary.csv");chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("CSV","*.csv"));var f=chooser.showSaveDialog(owner);if(f!=null)try{if(Files.exists(f.toPath())){var a=new Alert(Alert.AlertType.CONFIRMATION,"Replace existing CSV?",ButtonType.OK,ButtonType.CANCEL);a.initOwner(owner);if(a.showAndWait().orElse(ButtonType.CANCEL)!=ButtonType.OK)return;}Files.copy(latest,f.toPath(),StandardCopyOption.REPLACE_EXISTING);status.setText("Exported: "+f);}catch(Exception x){status.setText(x.toString());}});
  var path=new Button("Path MILP");path.setDisable(live==null);path.setTooltip(new Tooltip("Conservative candidate-path MILP on acyclic electrical infrastructure"));if(live!=null)path.setOnAction(e->live.accept("path"));var toolbar=new ToolBar(greedy,milp,path,gp,hybrid,compare,random);var sens=new Button("Sensitivity");var abl=new Button("Ablation");sens.setDisable(sensitivity==null);abl.setDisable(ablation==null);sens.setTooltip(new Tooltip("Cable-aware workspace: run sensitivity on current infrastructure"));abl.setTooltip(new Tooltip("Cable-aware workspace: compare allocation mechanisms"));if(sensitivity!=null)sens.setOnAction(e->sensitivity.run());if(ablation!=null)abl.setOnAction(e->ablation.run());var advanced=new Button("Advanced");advanced.setDisable(live==null);if(live!=null)advanced.setOnAction(e->live.accept("advanced"));toolbar.getItems().addAll(sens,abl,advanced,export);for(var b:List.of(greedy,milp,path,gp,hybrid,compare,random,sens,abl,advanced,export)){b.setGraphic(DeviceIcons.tool(b==path?"MILP":b==advanced?"Sensitivity":b.getText()));b.setContentDisplay(ContentDisplay.TOP);if(b.getTooltip()==null)b.setTooltip(new Tooltip(b.getText()));}var details=new TitledPane("Built-in fixture results",results);details.setExpanded(false);details.setAnimated(false);getChildren().addAll(toolbar,status,details);
 }
 private void run(String mode){latest=null;export.setDisable(true);var buttons=List.of(greedy,milp,gp,compare,random);buttons.forEach(b->b.setDisable(true));status.setText("Running "+mode+" research suite...");results.clear();
  Task<Path> task=new Task<>(){protected Path call() throws Exception {return OptimizationRunner.run(Path.of(System.getProperty("jyapras.projectRoot")),mode);}};
  task.setOnSucceeded(e->{buttons.forEach(b->b.setDisable(false));try{latest=task.getValue();results.setText(Files.readString(latest));status.setText("Verified evidence: "+latest.getParent());export.setDisable(false);}catch(Exception x){status.setText(x.toString());}});
  task.setOnFailed(e->{buttons.forEach(b->b.setDisable(false));status.setText("Failed: "+task.getException());});
  Thread worker=new Thread(task,"jyapras-optimization");worker.setDaemon(true);worker.start();
 }
}
