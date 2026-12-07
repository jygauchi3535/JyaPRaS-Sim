package org.jyapras.studio;
import javafx.concurrent.Task;
import javafx.geometry.Insets;
import javafx.scene.chart.*;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.stage.*;
import javafx.beans.property.ReadOnlyStringWrapper;
import java.nio.file.*;
import java.util.*;
import org.jyapras.sim.electrical.*;
/** Live snapshot optimization preview; no automatic application to the canvas. */
final class LiveOptimizationPane {
 private LiveOptimizationPane(){}
 static void open(Window owner,ElectricalExperiments.Input input,String mode){
  var dialog=new Dialog<ButtonType>();dialog.initOwner(owner);dialog.setTitle(switch(mode){case "milp"->"Live configuration MILP";case "gp"->"Live numerical GP";default->"Sequential MILP + GP";});dialog.getDialogPane().getButtonTypes().add(ButtonType.CLOSE);
  var hint=new Label("Snapshot only: no change to the live canvas. MILP selects among up to 10,000 enumerated configurations (12 requests max). GP sizes active cables at frozen currents and replays the selected routes. Sequential optimization is not a joint optimum.");hint.setWrapText(true);
  var req=new Label("Active requests: "+input.requests().stream().map(r->r.load()+"="+r.watts()+" W").toList());req.setWrapText(true);
  var objective=new ComboBox<String>();objective.getItems().addAll("admission","energy","renewable","loss");objective.setValue("loss");objective.setDisable(mode.equals("gp"));
  var priorities=new Label("admission: count, delivered W, loss, solar W; energy: delivered W, count, loss, solar W; renewable: count, delivered W, solar W, loss; loss: delivered W, loss, count, solar W. Lexicographic priorities prevent trivial zero-delivery loss minimization.");priorities.setWrapText(true);
  var budget=new TextField("100");budget.setDisable(mode.equals("milp"));
  var info=new Label("Ready. Run uses SciPy in the configured Python environment.");info.setWrapText(true);
  var run=new Button("Run optimization",DeviceIcons.tool("Start Power System"));var export=new Button("Export CSV",DeviceIcons.tool("Export CSV"));var preview=new Button("Save GP preview as...",DeviceIcons.tool("Save"));export.setDisable(true);preview.setDisable(true);
  var figure=new Button("Export SVG",DeviceIcons.tool("Export CSV"));figure.setDisable(true);var latest=new java.util.concurrent.atomic.AtomicReference<Path>();var table=new TableView<List<String>>();table.setPrefHeight(170);
  String[] labels={"Method","Granted","Delivered (W)","Supply (W)","Loss (W)","Solar delivered (W)"};for(int i=0;i<labels.length;i++){final int j=i;var col=new TableColumn<List<String>,String>(labels[i]);col.setCellValueFactory(f->{String val=f.getValue().get(j);return new ReadOnlyStringWrapper(j<2?val:String.format(Locale.ROOT,"%.4f",Double.parseDouble(val)));});col.setPrefWidth(i==0?150:125);table.getColumns().add(col);}
  var metric=new ComboBox<String>();metric.getItems().addAll("Delivered (W)","Loss (W)","Solar delivered (W)","Granted");metric.setValue("Loss (W)");var chart=new BarChart<String,Number>(new CategoryAxis(),new NumberAxis());chart.setAnimated(false);chart.setLegendVisible(false);chart.setPrefHeight(230);Runnable draw=()->{String m=metric.getValue();int index=switch(m){case "Delivered (W)"->2;case "Solar delivered (W)"->5;case "Granted"->1;default->4;};chart.setTitle(m);var series=new XYChart.Series<String,Number>();for(var r:table.getItems())series.getData().add(new XYChart.Data<>(r.getFirst(),Double.parseDouble(r.get(index))));chart.getData().setAll(series);};metric.setOnAction(e->draw.run());draw.run();
  run.setOnAction(e->{try{double b=Double.parseDouble(budget.getText());String o=objective.getValue();run.setDisable(true);export.setDisable(true);preview.setDisable(true);figure.setDisable(true);latest.set(null);table.getItems().clear();draw.run();info.setText("Executing snapshot optimization...");Task<Path> task=new Task<>(){protected Path call()throws Exception{return LiveOptimization.run(Path.of(System.getProperty("jyapras.projectRoot")),input,mode,o,b);}};task.setOnSucceeded(x->{run.setDisable(false);try{var path=task.getValue();var lines=Files.readAllLines(path);for(String l:lines.subList(1,lines.size()))table.getItems().add(List.of(l.split(",",-1)));draw.run();latest.set(path);export.setDisable(false);figure.setDisable(false);var replay=path.getParent().resolve("replay-status.txt");boolean valid=Files.exists(replay)&&Files.readString(replay).startsWith("PASS:");preview.setDisable(!valid);info.setText("Evidence: "+path.getParent()+(Files.exists(replay)?"\n"+Files.readString(replay):"\nConfiguration MILP / electrical replay completed."));}catch(Exception ex){info.setText("Display failed: "+ex);}});task.setOnFailed(x->{run.setDisable(false);info.setText("Failed: "+task.getException());});var thread=new Thread(task,"jyapras-live-optimization");thread.setDaemon(true);thread.start();}catch(Exception ex){info.setText("Error: "+ex.getMessage());}});
  figure.setOnAction(e->{var chooser=new FileChooser();chooser.setInitialFileName("live-optimization.svg");chooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("SVG","*.svg"));var f=chooser.showSaveDialog(owner);if(f!=null)try{var data=chart.getData().getFirst().getData();SvgBarChart.save(f.toPath(),chart.getTitle(),data.stream().map(XYChart.Data::getXValue).toList(),data.stream().map(d->d.getYValue().doubleValue()).toList());info.setText("Exported: "+f);}catch(Exception ex){info.setText("SVG export failed: "+ex.getMessage());}});
  export.setOnAction(e->save(owner,latest.get(),"live-optimization.csv",info));preview.setOnAction(e->{if(latest.get()!=null)save(owner,latest.get().getParent().resolve("gp-preview.jye"),"GP-optimized-preview.jye",info);});
  var body=new VBox(8,hint,req,new Label("Objective"),objective,priorities,new Label("Active conductor volume (% of baseline, per conductor; inactive cables unchanged)"),budget,new HBox(8,run,export,figure,preview),info,table,new HBox(8,new Label("Chart metric"),metric),chart);body.setPadding(new Insets(10));var scroll=new ScrollPane(body);scroll.setFitToWidth(true);scroll.setPrefViewportWidth(950);scroll.setPrefViewportHeight(680);dialog.getDialogPane().setContent(scroll);dialog.setResizable(true);dialog.show();
 }
 private static void save(Window owner,Path path,String name,Label info){if(path==null)return;var chooser=new FileChooser();chooser.setInitialFileName(name);var file=chooser.showSaveDialog(owner);if(file!=null)try{Files.copy(path,file.toPath());info.setText("Exported: "+file);}catch(Exception e){info.setText("Export failed (choose a new filename): "+e.getMessage());}}
}
