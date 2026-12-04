package org.jyapras.studio;

import javafx.application.Application;
import javafx.geometry.*;
import javafx.scene.*;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.scene.paint.Color;
import javafx.scene.shape.*;
import javafx.stage.*;
import org.jyapras.sim.topology.*;
import org.jyapras.sim.model.EnergyRequest;
import static org.jyapras.sim.infrastructure.Infrastructure.*;
import java.util.*;
import java.nio.file.Path;

/** Desktop view; no duplicated electrical equations. */
public final class Studio extends Application {
    private Design design=Design.figure5();
    private final Pane canvas=new Pane();
    private final VBox inspector=new VBox(8);
    private final TextArea log=new TextArea();
    private final Label status=new Label();
    private final ComboBox<String> source=new ComboBox<>(),load=new ComboBox<>();
    private final TextField energy=new TextField("10"),power=new TextField("10"),slots=new TextField("2"),hours=new TextField("0.5"),k=new TextField("2");
    private final Map<String,Group> visuals=new HashMap<>();
    private final Set<String> selectedPath=new HashSet<>();
    private String selectedDevice,selectedLink,connectFrom;
    private Kind placement;
    private boolean connecting,dirty;
    private Stage stage;
    private Path file;
    private int seq=1;
    private double zoom=1;
    private final Group canvasGroup=new Group(canvas);
    public static void main(String[] args){launch(args);}
    @Override public void start(Stage window){
        stage=window;stage.setTitle("JyaPRaS Studio v0.0.3 | SIM-M02");
        var root=new BorderPane();root.setStyle("-fx-font-family: 'Segoe UI'; -fx-font-size: 13px; -fx-background-color: #eaf0f6;");
        var heading=new Label("JyaPRaS Studio  /  Programmable Energy Infrastructure");heading.setStyle("-fx-font-size: 19px; -fx-font-weight: bold; -fx-text-fill: white;");
        var banner=new HBox(heading);banner.setPadding(new Insets(12));banner.setStyle("-fx-background-color: #17334b;");
        var tools=new ToolBar(button("New",()->replace(Design.empty())),button("Open",this::open),button("Save",this::save),button("Figure 5",()->replace(Design.figure5())),new Separator(),button("Select",()->{placement=null;connecting=false;connectFrom=null;message("Select or drag a device.");}),button("Connect",()->{placement=null;connecting=true;connectFrom=null;message("Select origin device, then destination device. Dedicated ports are created automatically.");}),button("Delete",this::delete),button("Validate",()->message("Valid infrastructure snapshot: "+design.graph().devices().size()+" devices; "+design.graph().ports().size()+" ports.")),button("Zoom +",()->zoom(1.15)),button("Zoom -",()->zoom(1/1.15)),button("Analyze",this::analyze));
        root.setTop(new VBox(banner,tools));
        var palette=new VBox(9,new Label("DEVICE LIBRARY"),button("+ Energy source",()->place(Kind.SOURCE)),button("+ Energy router",()->place(Kind.ROUTER)),button("+ Power switch*",()->place(Kind.ROUTER)),button("+ Energy load",()->place(Kind.LOAD)),new Separator(),new Label("* Router abstraction only.\nSwitch compatibility: M03."),new Label("Click a device type,\nthen click the canvas."));palette.setPadding(new Insets(12));palette.setPrefWidth(180);palette.setStyle("-fx-background-color: white;");root.setLeft(palette);
        canvas.setPrefSize(900,600);canvas.setMinSize(900,600);canvas.setStyle("-fx-background-color: white;");
        canvas.setOnMouseClicked(e->{if(e.getTarget()==canvas&&placement!=null){try{var kind=placement;var id=next(kind.name().substring(0,1));change(design.add(new Device(id,kind,e.getX(),e.getY())));selectedDevice=id;selectedLink=null;placement=null;render();}catch(Exception ex){error(ex);}}});
        var scroll=new ScrollPane(canvasGroup);scroll.setPannable(true);root.setCenter(new VBox(new Label("  ENERGY PLANE  |  Directed, regulated DC service links"),scroll));VBox.setVgrow(scroll,Priority.ALWAYS);
        inspector.setPadding(new Insets(12));inspector.setPrefWidth(255);inspector.setStyle("-fx-background-color: white;");var right=new ScrollPane(inspector);right.setFitToWidth(true);right.setPrefWidth(270);root.setRight(right);
        log.setEditable(false);log.setPrefRowCount(6);log.setStyle("-fx-font-family: monospace;");
        var bottom=new VBox(5,new Label("  FIXED-PATH ANALYSIS  |  No reservations or physical execution"),log,status);bottom.setPadding(new Insets(6));root.setBottom(bottom);
        stage.setScene(new Scene(root,1350,850));stage.setMinWidth(950);stage.setMinHeight(650);stage.setOnCloseRequest(e->{if(!confirmDiscard())e.consume();});refreshChoices();render();stage.show();message("Figure 5 loaded. Click Analyze to evaluate both candidate paths.");
    }
    private Button button(String name,Runnable action){var b=new Button(name);b.setOnAction(e->{try{action.run();}catch(Exception x){error(x);}});return b;}
    private void message(String s){status.setText(s);}
    private void error(Exception e){message("Error: "+e.getMessage());var a=new Alert(Alert.AlertType.ERROR,String.valueOf(e.getMessage()));a.initOwner(stage);a.showAndWait();}
    private String next(String prefix){String id;do{id=prefix+seq++;}while(design.graph().devices().containsKey(id)||design.graph().links().containsKey(id)||design.graph().ports().containsKey(id+".out")||design.graph().ports().containsKey(id+".in"));return id;}
    private void place(Kind kind){placement=kind;connecting=false;connectFrom=null;message("Click canvas to place "+kind);}
    private void zoom(double factor){zoom=Math.max(.35,Math.min(2.5,zoom*factor));canvas.setScaleX(zoom);canvas.setScaleY(zoom);}
    private void change(Design d){design=d;dirty=true;selectedPath.clear();log.clear();refreshChoices();render();}
    private boolean confirmDiscard(){if(!dirty)return true;var a=new Alert(Alert.AlertType.CONFIRMATION,"Discard unsaved topology changes?",ButtonType.YES,ButtonType.NO);a.initOwner(stage);return a.showAndWait().orElse(ButtonType.NO)==ButtonType.YES;}
    private void replace(Design d){if(!confirmDiscard())return;design=d;file=null;dirty=false;clearSelection();refreshChoices();render();}
    private void clearSelection(){selectedDevice=null;selectedLink=null;connectFrom=null;connecting=false;placement=null;selectedPath.clear();log.clear();}
    private FileChooser chooser(){var fc=new FileChooser();fc.getExtensionFilters().add(new FileChooser.ExtensionFilter("JyaPRaS design (*.jyp)","*.jyp"));return fc;}
    private void open(){if(!confirmDiscard())return;var f=chooser().showOpenDialog(stage);if(f==null)return;try{var d=Design.open(f.toPath());design=d;file=f.toPath();dirty=false;clearSelection();refreshChoices();render();message("Opened "+file);}catch(Exception e){error(e);}}
    private void save(){try{if(file==null){var f=chooser().showSaveDialog(stage);if(f==null)return;file=f.toPath();}design.save(file);dirty=false;message("Saved "+file);}catch(Exception e){error(e);}}
    private void delete(){if(selectedLink!=null){String id=selectedLink;selectedLink=null;change(design.deleteLink(id));}else if(selectedDevice!=null){String id=selectedDevice;selectedDevice=null;connectFrom=null;change(design.deleteDevice(id));}}
    private void refreshChoices(){var s=source.getValue();var d=load.getValue();source.getItems().setAll(new TreeSet<>(design.sources().keySet()));load.getItems().setAll(design.graph().devices().values().stream().filter(v->v.kind()==Kind.LOAD).map(Device::id).toList());if(source.getItems().contains(s))source.setValue(s);else source.getSelectionModel().selectFirst();if(load.getItems().contains(d))load.setValue(d);else load.getSelectionModel().selectFirst();}
    private void clickDevice(String id){selectedDevice=id;selectedLink=null;if(connecting){if(connectFrom==null){connectFrom=id;message("Origin: "+id+". Select destination.");}else{String origin=connectFrom;connectFrom=null;connecting=false;change(design.connect(next("e"),origin,id,.98,12));message("Connected "+origin+" -> "+id);}}render();}
    private void render(){
        canvas.getChildren().clear();visuals.clear();double width=900,height=600;for(var d:design.graph().devices().values()){width=Math.max(width,d.x()+100);height=Math.max(height,d.y()+100);}canvas.setPrefSize(width,height);
        for(double x=10;x<width;x+=24)for(double y=10;y<height;y+=24){if(x>2000||y>2000)continue;var dot=new Circle(x,y,.8,Color.web("#d3dce5"));dot.setMouseTransparent(true);canvas.getChildren().add(dot);}
        for(var l:design.graph().links().values())drawLink(l);
        for(var d:design.graph().devices().values())drawDevice(d);
        showInspector();
    }
    private void drawLink(Link l){var a=design.graph().device(design.from(l));var b=design.graph().device(design.to(l));double dx=b.x()-a.x(),dy=b.y()-a.y(),len=Math.hypot(dx,dy);if(len<1)len=1;double ux=dx/len,uy=dy/len;double sx=a.x()+ux*34,sy=a.y()+uy*34,ex=b.x()-ux*34,ey=b.y()-uy*34;
        Color c=selectedPath.contains(l.id())?Color.web("#16803c"):Objects.equals(selectedLink,l.id())?Color.web("#2563eb"):Color.web("#8293a5");var line=new Line(sx,sy,ex,ey);line.setStroke(c);line.setStrokeWidth(selectedPath.contains(l.id())?4:2);var hit=new Line(sx,sy,ex,ey);hit.setStroke(Color.TRANSPARENT);hit.setStrokeWidth(15);var arrow=new Polygon(ex,ey,ex-ux*11-uy*5,ey-uy*11+ux*5,ex-ux*11+uy*5,ey-uy*11-ux*5);arrow.setFill(c);var label=new Label(String.format(Locale.ROOT,"%s  %.2f W / %.3f",l.id(),l.capacityW(),l.efficiency()));label.setLayoutX((sx+ex)/2-45);label.setLayoutY((sy+ey)/2-24);label.setStyle("-fx-background-color: white; -fx-font-size: 11px;");var group=new Group(line,hit,arrow,label);group.setOnMouseClicked(e->{selectedLink=l.id();selectedDevice=null;render();e.consume();});canvas.getChildren().add(group);}
    private void drawDevice(Device d){var color=switch(d.kind()){case SOURCE->"#a66b16";case ROUTER->"#2563eb";case LOAD->"#475569";};var rect=new Rectangle(-30,-25,60,50);rect.setArcWidth(12);rect.setArcHeight(12);rect.setFill(Color.web(color));rect.setStroke(Objects.equals(selectedDevice,d.id())?Color.web("#14b8a6"):Color.web(color));rect.setStrokeWidth(4);var name=new Label(d.id());name.setStyle("-fx-text-fill:white;-fx-font-weight:bold;-fx-font-size:16px;");name.setLayoutX(-22);name.setLayoutY(-13);var type=new Label(d.kind().name());type.setLayoutX(-28);type.setLayoutY(29);type.setStyle("-fx-font-size:10px;-fx-font-weight:bold;");var g=new Group(rect,name,type);g.setLayoutX(d.x());g.setLayoutY(d.y());visuals.put(d.id(),g);var origin=new double[2];var moved=new boolean[1];g.setOnMousePressed(e->{origin[0]=e.getSceneX();origin[1]=e.getSceneY();moved[0]=false;e.consume();});g.setOnMouseDragged(e->{if(connecting||placement!=null)return;var p=canvas.sceneToLocal(e.getSceneX(),e.getSceneY());if(Math.hypot(e.getSceneX()-origin[0],e.getSceneY()-origin[1])>4)moved[0]=true;if(moved[0]){g.setLayoutX(Math.max(40,p.getX()));g.setLayoutY(Math.max(40,p.getY()));}e.consume();});g.setOnMouseReleased(e->{try{if(moved[0]){selectedDevice=d.id();selectedLink=null;change(design.move(d.id(),g.getLayoutX(),g.getLayoutY()));}else clickDevice(d.id());}catch(Exception ex){error(ex);}e.consume();});canvas.getChildren().add(g);}
    private TextField field(String label,String value){var f=new TextField(value);inspector.getChildren().addAll(new Label(label),f);return f;}
    private void showInspector(){inspector.getChildren().clear();inspector.getChildren().add(new Label("PROPERTY INSPECTOR"));
        if(selectedLink!=null){var l=design.graph().link(selectedLink);inspector.getChildren().add(new Label(l.id()+": "+design.from(l)+" -> "+design.to(l)));var cap=field("Input capacity (W)",""+l.capacityW());var eff=field("Efficiency (0 < eta <= 1)",""+l.efficiency());inspector.getChildren().add(button("Apply link settings",()->change(design.linkSettings(l.id(),Double.parseDouble(eff.getText()),Double.parseDouble(cap.getText())))));}
        else if(selectedDevice!=null){var d=design.graph().device(selectedDevice);inspector.getChildren().addAll(new Label(d.id()+" / "+d.kind()),new Label("Ports: "+design.graph().ports().values().stream().filter(p->p.deviceId().equals(d.id())).count()));if(d.kind()==Kind.SOURCE){var b=design.sources().get(d.id());var w=field("Source power (W)",""+b.powerW());var wh=field("Horizon budget (Wh)",""+b.energyWh());inspector.getChildren().add(button("Apply source settings",()->change(design.budget(d.id(),new Design.Budget(Double.parseDouble(w.getText()),Double.parseDouble(wh.getText()))))));}}
        inspector.getChildren().addAll(new Separator(),new Label("ANALYSIS REQUEST"),new Label("Source"),source,new Label("Destination"),load,new Label("Requested energy (Wh)"),energy,new Label("Maximum destination power (W)"),power,new Label("Slots"),slots,new Label("Slot duration (hours)"),hours,new Label("Candidate limit K"),k,button("Analyze routes",this::analyze));}
    private void analyze(){if(source.getValue()==null||load.getValue()==null)throw new IllegalArgumentException("Select source and load");int n=Integer.parseInt(slots.getText());if(n<1||n>10000)throw new IllegalArgumentException("Slots must be 1..10000");var r=new EnergyRequest("Q",load.getValue(),Set.of(source.getValue()),Double.parseDouble(energy.getText()),0,n-1,Double.parseDouble(power.getText()));var candidates=PathAnalysis.analyze(design,r,Double.parseDouble(hours.getText()),Integer.parseInt(k.getText()));selectedPath.clear();var result=new StringBuilder("Single request; empty ledger; compatible switch states assumed.\n");for(var c:candidates){result.append(String.format(Locale.ROOT,"%s  eta=%.6f  bound=%.3f Wh  %s%n",c.links(),c.efficiency(),c.boundWh(),c.feasible()?"FEASIBLE":"INFEASIBLE"));if(c.feasible()&&selectedPath.isEmpty())selectedPath.addAll(c.links());}if(selectedPath.isEmpty())result.append("No feasible evaluated candidate (not a global infeasibility proof).\n");else result.append("First feasible candidate highlighted; no resources committed.\n");log.setText(result.toString());render();message("Analyzed "+candidates.size()+" candidate(s).");}
}
