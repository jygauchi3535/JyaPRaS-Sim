package org.jyapras.studio;

import javafx.application.Application;
import javafx.animation.*;
import javafx.util.Duration;
import java.nio.file.Files;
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
    private final Set<String> selectedPath=new HashSet<>(), rejectedPath=new HashSet<>();
    private final Map<String,DeliveryPreview.Flow> flow=new HashMap<>();
    private final Label dashboard=new Label("No analysis yet"), guide=new Label("1. Choose source and load.  2. Set requested Wh.  3. Analyze.  4. Step or Play.");
    private DeliveryPreview.Result preview;
    private int cursor;
    private Timeline timer;
    private boolean playback;
    private double shownSource,shownDelivered;
    private void invalidateRequest(){if(preview!=null){resetPreview();log.clear();renderGraph();message("Request changed; analyze again.");}}
    private void resetPreview(){if(timer!=null)timer.stop();playback=false;preview=null;cursor=0;shownSource=shownDelivered=0;flow.clear();selectedPath.clear();rejectedPath.clear();dashboard.setText("No analysis yet");}
    private void step(){if(preview==null||preview.chosen().isEmpty()){message("Analyze a feasible request first.");return;}if(cursor>=preview.slots().size()){if(timer!=null)timer.stop();message("Preview complete. Analyze again to reset.");return;}var slot=preview.slots().get(cursor++);flow.clear();for(var f:slot.flows())flow.put(f.link(),f);shownSource+=slot.sourceWh();shownDelivered+=slot.deliveredWh();dashboard.setText(String.format(Locale.ROOT,"MODELED slot %d/%d | Source %.3f Wh | Delivered %.3f Wh | Loss %.3f Wh",cursor,preview.slots().size(),shownSource,shownDelivered,shownSource-shownDelivered));log.appendText(String.format(Locale.ROOT,"SLOT %d: destination %.3f W; delivered %.3f Wh%n",slot.index(),slot.destinationW(),slot.deliveredWh()));renderGraph();if(cursor==preview.slots().size()){if(timer!=null)timer.stop();playback=false;message("Modeled preview complete; no resources reserved.");}}
    private void play(){if(preview==null||preview.chosen().isEmpty()||cursor>=preview.slots().size()){message("Analyze first, or analyze again to reset.");return;}if(timer!=null)timer.stop();timer=new Timeline(new KeyFrame(Duration.seconds(1),e->step()));timer.setCycleCount(Animation.INDEFINITE);playback=true;timer.play();}
    private void pause(){if(timer!=null)timer.stop();playback=false;message("Preview paused.");}
    private void exportReport(){if(preview==null)throw new IllegalStateException("Analyze first");var fc=new FileChooser();fc.getExtensionFilters().add(new FileChooser.ExtensionFilter("Text report","*.txt"));var f=fc.showSaveDialog(stage);if(f!=null)try{Files.writeString(f.toPath(),"JyaPRaS single-request modeled preview; no reservations\n"+dashboard.getText()+"\n"+log.getText());}catch(Exception ex){error(ex);}}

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
        stage=window;stage.setTitle("JyaPRaS Studio v0.0.3.1 | Energy delivery preview");
        var root=new BorderPane();root.setStyle("-fx-font-family: 'Segoe UI'; -fx-font-size: 13px; -fx-background-color: #eaf0f6;");
        var heading=new Label("JyaPRaS Studio  /  Programmable Energy Infrastructure");heading.setStyle("-fx-font-size: 19px; -fx-font-weight: bold; -fx-text-fill: white;");
        var banner=new HBox(heading);banner.setPadding(new Insets(12));banner.setStyle("-fx-background-color: #17334b;");
        var tools=new ToolBar(button("New",()->replace(Design.empty())),button("Open",this::open),button("Save",this::save),button("Figure 5",()->scenario(false)),button("Home demo",()->scenario(true)),new Separator(),button("Select",()->{placement=null;connecting=false;connectFrom=null;message("Select or drag a device.");}),button("Connect",()->{placement=null;connecting=true;connectFrom=null;message("Select origin device, then destination device. Dedicated ports are created automatically.");}),button("Delete",this::delete),button("Validate",()->message("Valid infrastructure snapshot: "+design.graph().devices().size()+" devices; "+design.graph().ports().size()+" ports.")),button("Zoom +",()->zoom(1.15)),button("Zoom -",()->zoom(1/1.15)),button("Analyze",this::analyze));
        root.setTop(new VBox(banner,tools,new ToolBar(button("Step slot",this::step),button("Play preview",this::play),button("Pause",this::pause),button("Export report",this::exportReport),guide)));
        var palette=new VBox(9,new Label("DEVICE LIBRARY"),button("+ Energy source",()->place(Kind.SOURCE)),button("+ Energy router",()->place(Kind.ROUTER)),button("+ Power switch*",()->place(Kind.ROUTER)),button("+ Energy load",()->place(Kind.LOAD)),new Separator(),new Label("* Router abstraction only.\nSwitch compatibility: M03."),new Label("Click a device type,\nthen click the canvas."));palette.setPadding(new Insets(12));palette.setPrefWidth(180);palette.setStyle("-fx-background-color: white;");root.setLeft(palette);
        canvas.setPrefSize(900,600);canvas.setMinSize(900,600);canvas.setStyle("-fx-background-color: white;");
        canvas.setOnMouseClicked(e->{if(e.getTarget()==canvas&&placement!=null){try{var kind=placement;var id=next(kind.name().substring(0,1));change(design.add(new Device(id,kind,e.getX(),e.getY())));selectedDevice=id;selectedLink=null;placement=null;render();}catch(Exception ex){error(ex);}}});
        var scroll=new ScrollPane(canvasGroup);scroll.setPannable(true);root.setCenter(new VBox(new Label("  ENERGY PLANE  |  Directed, regulated DC service links"),scroll));VBox.setVgrow(scroll,Priority.ALWAYS);
        inspector.setPadding(new Insets(12));inspector.setPrefWidth(255);inspector.setStyle("-fx-background-color: white;");var right=new ScrollPane(inspector);right.setFitToWidth(true);right.setPrefWidth(270);root.setRight(right);
        log.setEditable(false);log.setPrefRowCount(6);log.setStyle("-fx-font-family: monospace;");
        dashboard.setStyle("-fx-font-size: 15px; -fx-font-weight: bold; -fx-text-fill: #17334b;");var bottom=new VBox(5,dashboard,new Label("  SINGLE-REQUEST PREVIEW | No reservations or physical execution"),log,status);bottom.setPadding(new Insets(6));root.setBottom(bottom);
        stage.setScene(new Scene(root,1350,850));stage.setMinWidth(950);stage.setMinHeight(650);stage.setOnCloseRequest(e->{if(!confirmDiscard())e.consume();});refreshChoices();render();for(var f:List.of(energy,power,slots,hours,k))f.textProperty().addListener((o,a,b)->invalidateRequest());source.valueProperty().addListener((o,a,b)->invalidateRequest());load.valueProperty().addListener((o,a,b)->invalidateRequest());stage.show();message("Figure 5 loaded. Click Analyze to evaluate both candidate paths.");
    }
    private Button button(String name,Runnable action){var b=new Button(name);b.setOnAction(e->{try{action.run();}catch(Exception x){error(x);}});return b;}
    private void message(String s){status.setText(s);}
    private void error(Exception e){message("Error: "+e.getMessage());var a=new Alert(Alert.AlertType.ERROR,String.valueOf(e.getMessage()));a.initOwner(stage);a.showAndWait();}
    private String next(String prefix){String id;do{id=prefix+seq++;}while(design.graph().devices().containsKey(id)||design.graph().links().containsKey(id)||design.graph().ports().containsKey(id+".out")||design.graph().ports().containsKey(id+".in"));return id;}
    private void place(Kind kind){placement=kind;connecting=false;connectFrom=null;message("Click canvas to place "+kind);}
    private void zoom(double factor){zoom=Math.max(.35,Math.min(2.5,zoom*factor));canvas.setScaleX(zoom);canvas.setScaleY(zoom);}
    private void change(Design d){resetPreview();design=d;dirty=true;log.clear();refreshChoices();render();}
    private boolean confirmDiscard(){if(!dirty)return true;var a=new Alert(Alert.AlertType.CONFIRMATION,"Discard unsaved topology changes?",ButtonType.YES,ButtonType.NO);a.initOwner(stage);return a.showAndWait().orElse(ButtonType.NO)==ButtonType.YES;}
    private void scenario(boolean home){if(!confirmDiscard())return;design=home?DeliveryPreview.home():Design.figure5();file=null;dirty=false;clearSelection();refreshChoices();source.setValue(home?"Solar_PV":"S");load.setValue(home?"Computer":"D");energy.setText(home?"80":"10");power.setText(home?"80":"10");slots.setText("2");hours.setText("0.5");k.setText("2");render();message("Demo loaded. Click Analyze.");}
    private void replace(Design d){if(!confirmDiscard())return;design=d;file=null;dirty=false;clearSelection();refreshChoices();render();}
    private void clearSelection(){resetPreview();selectedDevice=null;selectedLink=null;connectFrom=null;connecting=false;placement=null;selectedPath.clear();log.clear();}
    private FileChooser chooser(){var fc=new FileChooser();fc.getExtensionFilters().add(new FileChooser.ExtensionFilter("JyaPRaS design (*.jyp)","*.jyp"));return fc;}
    private void open(){if(!confirmDiscard())return;var f=chooser().showOpenDialog(stage);if(f==null)return;try{var d=Design.open(f.toPath());design=d;file=f.toPath();dirty=false;clearSelection();refreshChoices();render();message("Opened "+file);}catch(Exception e){error(e);}}
    private void save(){try{if(file==null){var f=chooser().showSaveDialog(stage);if(f==null)return;file=f.toPath();}design.save(file);dirty=false;message("Saved "+file);}catch(Exception e){error(e);}}
    private void delete(){if(selectedLink!=null){String id=selectedLink;selectedLink=null;change(design.deleteLink(id));}else if(selectedDevice!=null){String id=selectedDevice;selectedDevice=null;connectFrom=null;change(design.deleteDevice(id));}}
    private void refreshChoices(){var s=source.getValue();var d=load.getValue();source.getItems().setAll(new TreeSet<>(design.sources().keySet()));load.getItems().setAll(design.graph().devices().values().stream().filter(v->v.kind()==Kind.LOAD).map(Device::id).toList());if(source.getItems().contains(s))source.setValue(s);else source.getSelectionModel().selectFirst();if(load.getItems().contains(d))load.setValue(d);else load.getSelectionModel().selectFirst();}
    private void clickDevice(String id){selectedDevice=id;selectedLink=null;if(connecting){if(connectFrom==null){connectFrom=id;message("Origin: "+id+". Select destination.");}else{String origin=connectFrom;connectFrom=null;connecting=false;change(design.connect(next("e"),origin,id,.98,12));message("Connected "+origin+" -> "+id);}}render();}
    private void render(){renderGraph();showInspector();}
    private void renderGraph(){
        canvas.getChildren().clear();visuals.clear();double width=900,height=600;for(var d:design.graph().devices().values()){width=Math.max(width,d.x()+100);height=Math.max(height,d.y()+100);}canvas.setPrefSize(width,height);
        for(double x=10;x<width;x+=24)for(double y=10;y<height;y+=24){if(x>2000||y>2000)continue;var dot=new Circle(x,y,.8,Color.web("#d3dce5"));dot.setMouseTransparent(true);canvas.getChildren().add(dot);}
        for(var l:design.graph().links().values())drawLink(l);
        for(var d:design.graph().devices().values())drawDevice(d);
    }
    private void drawLink(Link l){var a=design.graph().device(design.from(l));var b=design.graph().device(design.to(l));double dx=b.x()-a.x(),dy=b.y()-a.y(),len=Math.hypot(dx,dy);if(len<1)len=1;double ux=dx/len,uy=dy/len;double sx=a.x()+ux*34,sy=a.y()+uy*34,ex=b.x()-ux*34,ey=b.y()-uy*34;
        Color c=selectedPath.contains(l.id())?Color.web("#16803c"):Objects.equals(selectedLink,l.id())?Color.web("#2563eb"):rejectedPath.contains(l.id())?Color.web("#dc2626"):Color.web("#8293a5");var line=new Line(sx,sy,ex,ey);line.setStroke(c);line.setStrokeWidth(selectedPath.contains(l.id())?4:2);var hit=new Line(sx,sy,ex,ey);hit.setStroke(Color.TRANSPARENT);hit.setStrokeWidth(15);var arrow=new Polygon(ex,ey,ex-ux*11-uy*5,ey-uy*11+ux*5,ex-ux*11+uy*5,ey-uy*11-ux*5);arrow.setFill(c);var f=flow.get(l.id());var label=new Label(f==null?String.format(Locale.ROOT,"%s  %.2f W / %.3f",l.id(),l.capacityW(),l.efficiency()):String.format(Locale.ROOT,"%s: %.2f -> %.2f W",l.id(),f.inputW(),f.outputW()));label.setLayoutX((sx+ex)/2-45);label.setLayoutY((sy+ey)/2-24);label.setStyle("-fx-background-color: white; -fx-font-size: 11px;");var group=new Group(line,hit,arrow,label);group.setOnMouseClicked(e->{selectedLink=l.id();selectedDevice=null;render();e.consume();});canvas.getChildren().add(group);}
    private void drawDevice(Device d){var color=switch(d.kind()){case SOURCE->"#a66b16";case ROUTER->"#2563eb";case LOAD->"#475569";};var rect=new Rectangle(-30,-25,60,50);rect.setArcWidth(12);rect.setArcHeight(12);rect.setFill(Color.web(color));rect.setStroke(Objects.equals(selectedDevice,d.id())?Color.web("#14b8a6"):Color.web(color));rect.setStrokeWidth(4);var name=new Label(switch(d.kind()){case SOURCE->"\u26A1";case ROUTER->"\u21C4";case LOAD->"\u2302";});name.setStyle("-fx-text-fill:white;-fx-font-weight:bold;-fx-font-size:16px;");name.setLayoutX(-22);name.setLayoutY(-13);var type=new Label(d.id()+" / "+d.kind()+ (d.kind()==Kind.SOURCE?String.format(Locale.ROOT,"\n%.1f W available",design.sources().get(d.id()).powerW()):""));type.setLayoutX(-45);type.setLayoutY(29);type.setStyle("-fx-font-size:10px;-fx-font-weight:bold;");var g=new Group(rect,name,type);Tooltip.install(g,new Tooltip(d.id()+" 窶・"+switch(d.kind()){case SOURCE->"Supplies energy within W and Wh budgets";case ROUTER->"Intermediate regulated energy service; no independent switching yet";case LOAD->"Destination: select as request target";}));g.setLayoutX(d.x());g.setLayoutY(d.y());visuals.put(d.id(),g);var origin=new double[2];var moved=new boolean[1];g.setOnMousePressed(e->{origin[0]=e.getSceneX();origin[1]=e.getSceneY();moved[0]=false;e.consume();});g.setOnMouseDragged(e->{if(connecting||placement!=null)return;var p=canvas.sceneToLocal(e.getSceneX(),e.getSceneY());if(Math.hypot(e.getSceneX()-origin[0],e.getSceneY()-origin[1])>4)moved[0]=true;if(moved[0]){g.setLayoutX(Math.max(40,p.getX()));g.setLayoutY(Math.max(40,p.getY()));}e.consume();});g.setOnMouseReleased(e->{try{if(moved[0]){selectedDevice=d.id();selectedLink=null;change(design.move(d.id(),g.getLayoutX(),g.getLayoutY()));}else {boolean wasConnecting=connecting;clickDevice(d.id());if(e.getClickCount()==2&&!wasConnecting)configure(d.id());}}catch(Exception ex){error(ex);}e.consume();});canvas.getChildren().add(g);}
    private void configure(String id){var d=design.graph().device(id);var dialog=new Dialog<ButtonType>();dialog.initOwner(stage);dialog.setTitle("Configure "+id);dialog.getDialogPane().getButtonTypes().addAll(ButtonType.OK,ButtonType.CANCEL);var name=new TextField(id);var box=new VBox(8,new Label(d.kind()+" 窶・device identifier"),name);var w=new TextField(); var wh=new TextField();if(d.kind()==Kind.SOURCE){var b=design.sources().get(id);w.setText(""+b.powerW());wh.setText(""+b.energyWh());box.getChildren().addAll(new Label("Available power (W)"),w,new Label("Horizon budget (Wh)"),wh);}else if(d.kind()==Kind.LOAD){box.getChildren().add(new Label("Select this load in the request panel to configure demand."));}else{box.getChildren().add(new Label("Transit device; configure capacity and efficiency on each link."));}dialog.getDialogPane().setContent(box);if(dialog.showAndWait().orElse(ButtonType.CANCEL)==ButtonType.OK){var updated=DeliveryPreview.rename(design,id,name.getText());if(d.kind()==Kind.SOURCE)updated=updated.budget(name.getText(),new Design.Budget(Double.parseDouble(w.getText()),Double.parseDouble(wh.getText())));selectedDevice=name.getText();change(updated);if(d.kind()==Kind.LOAD)load.setValue(selectedDevice);}}
    private TextField field(String label,String value){var f=new TextField(value);inspector.getChildren().addAll(new Label(label),f);return f;}
    private void showInspector(){inspector.getChildren().clear();inspector.getChildren().add(new Label("PROPERTY INSPECTOR"));
        if(selectedLink!=null){var l=design.graph().link(selectedLink);inspector.getChildren().add(new Label(l.id()+": "+design.from(l)+" -> "+design.to(l)));var cap=field("Input capacity (W)",""+l.capacityW());var eff=field("Efficiency (0 < eta <= 1)",""+l.efficiency());inspector.getChildren().add(button("Apply link settings",()->change(design.linkSettings(l.id(),Double.parseDouble(eff.getText()),Double.parseDouble(cap.getText())))));}
        else if(selectedDevice!=null){var d=design.graph().device(selectedDevice);inspector.getChildren().addAll(new Label(d.id()+" / "+d.kind()),new Label("Ports: "+design.graph().ports().values().stream().filter(p->p.deviceId().equals(d.id())).count()),button("Configure / rename",()->configure(d.id())));if(d.kind()==Kind.LOAD)inspector.getChildren().add(button("Request energy here",()->{load.setValue(d.id());message("Set requested Wh and click Analyze routes.");}));if(d.kind()==Kind.ROUTER){for(var l:design.graph().links().values())if(design.from(l).equals(d.id())||design.to(l).equals(d.id()))inspector.getChildren().add(new Label(l.id()+": "+design.from(l)+" -> "+design.to(l)));}if(d.kind()==Kind.SOURCE){var b=design.sources().get(d.id());var w=field("Source power (W)",""+b.powerW());var wh=field("Horizon budget (Wh)",""+b.energyWh());inspector.getChildren().add(button("Apply source settings",()->change(design.budget(d.id(),new Design.Budget(Double.parseDouble(w.getText()),Double.parseDouble(wh.getText()))))));}}
        inspector.getChildren().addAll(new Separator(),new Label("ANALYSIS REQUEST"),new Label("Source"),source,new Label("Destination"),load,new Label("Requested energy (Wh)"),energy,new Label("Maximum destination power (W)"),power,new Label("Slots"),slots,new Label("Slot duration (hours)"),hours,new Label("Candidate limit K"),k,button("Analyze routes",this::analyze));}
    private void analyze(){resetPreview();if(source.getValue()==null||load.getValue()==null)throw new IllegalArgumentException("Select source and load");int n=Integer.parseInt(slots.getText());if(n<1||n>10000)throw new IllegalArgumentException("Slots must be 1..10000");var r=new EnergyRequest("Q",load.getValue(),Set.of(source.getValue()),Double.parseDouble(energy.getText()),0,n-1,Double.parseDouble(power.getText()));preview=DeliveryPreview.evaluate(design,r,Double.parseDouble(hours.getText()),Integer.parseInt(k.getText()));var result=new StringBuilder("REQUEST: "+r.energyWh()+" Wh to "+r.destination()+"; empty ledger, compatible switch states assumed.\n");for(var c:preview.candidates()){boolean feasible=c.boundWh()>=r.energyWh();result.append(String.format(Locale.ROOT,"%s efficiency=%.4f bound=%.3f Wh %s%n",c.links(),c.efficiency(),c.boundWh(),feasible?"FEASIBLE":"INFEASIBLE"));if(!feasible)rejectedPath.addAll(c.links());}if(preview.chosen().isPresent()){selectedPath.addAll(preview.chosen().get().links());dashboard.setText(String.format(Locale.ROOT,"PLANNED: Source %.3f Wh | Destination %.3f Wh | Loss %.3f Wh",preview.sourceWh(),preview.deliveredWh(),preview.lossWh()));result.append("First feasible route selected. Click Step slot or Play preview to inspect modeled delivery.\n");}else{dashboard.setText("No feasible evaluated route; no modeled delivery");result.append("No feasible evaluated candidate (not a global infeasibility proof).\n");}log.setText(result.toString());render();message("Analysis complete; no resources committed.");}
}
