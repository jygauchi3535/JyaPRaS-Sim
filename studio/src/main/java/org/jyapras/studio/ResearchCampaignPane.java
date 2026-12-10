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
import org.jyapras.sim.electrical.ResearchCampaign;
/** Explicitly launched, paired synthetic workload campaigns. */
final class ResearchCampaignPane {
 static void open(Window owner){
  var dialog=new Dialog<ButtonType>();dialog.initOwner(owner);dialog.setTitle("Research campaign — seeded synthetic infrastructure");dialog.getDialogPane().getButtonTypes().add(ButtonType.CLOSE);
  var config=new TextArea("family=residential\nsizes=4,16\nseeds=11,12\nintensities=1\nmethods=greedy,small-first,path-milp\n");config.setPrefRowCount(7);
  var info=new Label("Development smoke configuration. Formal campaigns should follow software freeze.");info.setWrapText(true);
  var out=new TextArea();out.setEditable(false);out.setPrefRowCount(12);var run=new Button("Run campaign");var load=new Button("Load configuration");var save=new Button("Save configuration");var publish=new Button("Publication package");publish.setDisable(true);var export=new Button("Export summary CSV");export.setDisable(true);var dev=new CheckBox("Development smoke run");dev.setSelected(true);var latest=new java.util.concurrent.atomic.AtomicReference<Path>();var busy=new java.util.concurrent.atomic.AtomicBoolean(false);
  load.setOnAction(e->{var c=new FileChooser();c.getExtensionFilters().add(new FileChooser.ExtensionFilter("Campaign properties","*.properties"));var f=c.showOpenDialog(owner);if(f!=null)try{String t=Files.readString(f.toPath());ResearchCampaign.parse(t);config.setText(t);}catch(Exception ex){info.setText(ex.toString());}});
  save.setOnAction(e->{try{var cfg=ResearchCampaign.parse(config.getText());var c=new FileChooser();c.setInitialFileName("campaign.properties");var f=c.showSaveDialog(owner);if(f!=null){Files.writeString(f.toPath(),cfg.text(),StandardOpenOption.CREATE_NEW);info.setText("Saved: "+f);}}catch(Exception ex){info.setText(ex.toString());}});
  export.setOnAction(e->{var c=new FileChooser();c.setInitialFileName("campaign-summary.csv");var f=c.showSaveDialog(owner);if(f!=null)try{Files.copy(latest.get(),f.toPath());info.setText("Exported: "+f);}catch(Exception ex){info.setText(ex.toString());}});
  publish.setOnAction(e->{if(latest.get()!=null)PublicationPane.open(owner,latest.get().getParent());});
  run.setOnAction(e->{try{var cfg=ResearchCampaign.parse(config.getText());boolean development=dev.isSelected();if(!development){var confirm=new Alert(Alert.AlertType.CONFIRMATION,"Start a research campaign before the software freeze?",ButtonType.OK,ButtonType.CANCEL);confirm.initOwner(owner);if(confirm.showAndWait().orElse(ButtonType.CANCEL)!=ButtonType.OK)return;}busy.set(true);run.setDisable(true);load.setDisable(true);save.setDisable(true);config.setDisable(true);dev.setDisable(true);export.setDisable(true);publish.setDisable(true);out.clear();Task<Path> task=new Task<>(){protected Path call()throws Exception{return ResearchCampaign.run(Path.of(System.getProperty("jyapras.projectRoot")),cfg,this::updateMessage,development);}};info.textProperty().bind(task.messageProperty());Runnable finish=()->{info.textProperty().unbind();busy.set(false);run.setDisable(false);load.setDisable(false);save.setDisable(false);config.setDisable(false);dev.setDisable(false);};task.setOnSucceeded(x->{finish.run();try{latest.set(task.getValue());out.setText(Files.readString(latest.get()));info.setText((Files.exists(latest.get().getParent().resolve("SUCCESS.txt"))?"Completed successfully: ":"Completed with failures: ")+latest.get().getParent());export.setDisable(false);publish.setDisable(false);}catch(Exception ex){info.setText(ex.toString());}});task.setOnFailed(x->{finish.run();info.setText("Failed: "+task.getException());});var worker=new Thread(task,"jyapras-campaign");worker.setDaemon(true);worker.start();}catch(Exception ex){info.setText(ex.toString());}});
  dialog.setOnCloseRequest(e->{if(busy.get())e.consume();});var body=new VBox(8,new Label("Sizes = number of requests; seeds = independent paired workloads; intensity = demand multiplier."),config,dev,new HBox(6,load,save,run,export,publish),info,out);body.setPadding(new javafx.geometry.Insets(10));dialog.getDialogPane().setContent(body);dialog.getDialogPane().setPrefWidth(950);dialog.setResizable(true);dialog.show();
 }
}
