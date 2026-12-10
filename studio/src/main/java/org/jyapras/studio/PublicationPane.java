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
import javafx.stage.Window;
import javafx.beans.property.SimpleStringProperty;
import java.nio.file.*;
import java.util.*;
/** Read-only summary and explicit packaging of a completed campaign. */
final class PublicationPane {
 static String format(String s,int j){if(j>=7){if(s.isBlank())return "N/A";try{return String.format(Locale.ROOT,"%.4f",Double.parseDouble(s));}catch(NumberFormatException ignored){}}return s;}
 static void open(Window owner,Path run){
  var d=new Dialog<ButtonType>();d.initOwner(owner);d.setTitle("Research dashboard — publication preview");d.getDialogPane().getButtonTypes().add(ButtonType.CLOSE);
  var info=new Label("Source: "+run);info.setWrapText(true);
  var table=new TableView<String[]>();table.setPrefHeight(360);
  try{var lines=Files.readAllLines(run.resolve("statistics.csv"));var headers=lines.get(0).split(",",-1);for(int i=0;i<headers.length;i++){final int j=i;var col=new TableColumn<String[],String>(headers[i].replace("n_pass","Passed").replace("ci95_low","95% CI low").replace("ci95_high","95% CI high"));col.setCellValueFactory(v->new SimpleStringProperty(format(v.getValue()[j],j)));col.setPrefWidth(115);table.getColumns().add(col);}for(String line:lines.subList(1,lines.size())){var a=line.split(",",-1);if(a.length==headers.length)table.getItems().add(a);}}catch(Exception ex){info.setText(ex.toString());}
  var paper=new ComboBox<String>();paper.getItems().addAll("P1-C","P2-C");paper.setValue("P2-C");var export=new Button("Generate figures, LaTeX and evidence ZIP");
  export.setOnAction(e->{String selected=paper.getValue();export.setDisable(true);Task<String> task=new Task<>(){protected String call()throws Exception{Path root=Path.of(System.getProperty("jyapras.projectRoot"));var p=new ProcessBuilder("python",root.resolve("scripts/PublicationPackage.py").toString(),root.toString(),run.toString(),selected).redirectErrorStream(true).start();String text=new String(p.getInputStream().readAllBytes(),java.nio.charset.StandardCharsets.UTF_8);if(p.waitFor()!=0)throw new IllegalStateException(text);return text;}};task.setOnSucceeded(x->{export.setDisable(false);info.setText(task.getValue());});task.setOnFailed(x->{export.setDisable(false);info.setText(task.getException().toString());});var thread=new Thread(task,"publication-export");thread.setDaemon(true);thread.start();});
  var body=new VBox(8,info,table,new Label("Manuscript label (does not confer research acceptance)"),paper,export);body.setPadding(new javafx.geometry.Insets(10));d.getDialogPane().setContent(body);d.getDialogPane().setPrefWidth(1050);d.setResizable(true);d.show();
 }
}
