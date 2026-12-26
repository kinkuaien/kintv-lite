import AppKit
import CoreText

func color(_ rgb:Int)->CGColor {
    CGColor(srgbRed:CGFloat(rgb>>16)/255,green:CGFloat(rgb>>8 & 255)/255,blue:CGFloat(rgb & 255)/255,alpha:1)
}
func render(_ file:String,_ width:Int,_ banner:Bool) throws {
    let h=banner ? width*9/16 : width
    let cs=CGColorSpace(name:CGColorSpace.sRGB)!
    let c=CGContext(data:nil,width:width,height:h,bitsPerComponent:8,bytesPerRow:0,space:cs,bitmapInfo:CGImageAlphaInfo.premultipliedLast.rawValue)!
    let w:CGFloat=banner ? 640:512, height:CGFloat=banner ? 360:512
    c.scaleBy(x:CGFloat(width)/w,y:CGFloat(h)/height)
    func grad(_ colors:[Int],_ a:CGPoint,_ b:CGPoint) {
        c.drawLinearGradient(CGGradient(colorsSpace:cs,colors:colors.map(color) as CFArray,locations:nil)!,start:a,end:b,options:[.drawsBeforeStartLocation,.drawsAfterEndLocation])
    }
    let r:CGFloat=banner ? 0:115
    let box=CGPath(roundedRect:CGRect(x:0,y:0,width:w,height:height),cornerWidth:r,cornerHeight:r,transform:nil)
    c.addPath(box);c.clip()
    grad([0x172c48,0x0a1227,0x060918],CGPoint(x:0,y:height),CGPoint(x:w,y:0))
    func glow(_ x:CGFloat,_ y:CGFloat,_ radius:CGFloat,_ tint:Int,_ alpha:CGFloat) {
        let g=CGGradient(colorsSpace:cs,colors:[color(tint).copy(alpha:alpha)!,color(tint).copy(alpha:0)!] as CFArray,locations:nil)!
        c.drawRadialGradient(g,startCenter:CGPoint(x:x,y:y),startRadius:0,endCenter:CGPoint(x:x,y:y),endRadius:radius,options:[])
    }
    glow(w*0.82,height*1.06,height*0.83,0x1ba9de,0.25)
    glow(w*0.12,-height*0.17,height*0.8,0x5442ff,0.36)
    if !banner { c.addPath(box);c.setStrokeColor(color(0xb5e8ff).copy(alpha:0.26)!);c.setLineWidth(5);c.strokePath() }
    c.saveGState()
    if banner { c.translateBy(x:28,y:45);c.scaleBy(x:0.53,y:0.53) }
    let screen=CGPath(roundedRect:CGRect(x:45,y:145,width:422,height:266),cornerWidth:46,cornerHeight:46,transform:nil)
    c.saveGState()
    c.addPath(screen)
    c.setLineWidth(26)
    c.replacePathWithStrokedPath()
    c.move(to:CGPoint(x:178,y:88));c.addLine(to:CGPoint(x:334,y:88))
    c.addPath(CGPath(roundedRect:CGRect(x:168,y:75,width:176,height:25),cornerWidth:12,cornerHeight:12,transform:nil))
    c.clip()
    grad([0xa3ffef,0x5abfff,0x8885ff],CGPoint(x:80,y:425),CGPoint(x:380,y:80))
    c.restoreGState()
    if !banner {
        let attrs:[NSAttributedString.Key:Any]=[.font:NSFont(name:"AvenirNext-Heavy",size:85)!, .kern:0,.foregroundColor:NSColor.white]
        c.textPosition=CGPoint(x:234,y:247)
        CTLineDraw(CTLineCreateWithAttributedString(NSAttributedString(string:"LITE",attributes:attrs)),c)
        c.translateBy(x:39,y:145); c.scaleBy(x:0.44,y:0.52)
    } else {
        c.translateBy(x:116,y:139); c.scaleBy(x:0.53,y:0.54)
    }
    func blade(_ x:CGFloat,_ y:CGFloat,_ X:CGFloat,_ Y:CGFloat,_ colors:[Int]) {
        c.saveGState()
        c.move(to:CGPoint(x:x,y:y));c.addLine(to:CGPoint(x:X,y:Y))
        c.setLineWidth(82);c.setLineCap(.round);c.replacePathWithStrokedPath();c.clip()
        grad(colors,CGPoint(x:x,y:y),CGPoint(x:X,y:Y))
        c.restoreGState()
    }
    blade(154,132,154,380,[0x99baf8,0xe7f6ff,0xffffff])
    blade(256,256,369,132,[0x273caf,0x566bff,0x9b8aff])
    blade(256,256,369,380,[0x3387ff,0x36d4fc,0x95ffea])
    c.restoreGState()
    if banner {
        func label(_ s:String,_ font:String,_ size:CGFloat,_ x:CGFloat,_ y:CGFloat,_ track:CGFloat,_ tint:Int) {
            let attrs:[NSAttributedString.Key:Any]=[.font:NSFont(name:font,size:size)!, .kern:track,.foregroundColor:NSColor(cgColor:color(tint))!]
            c.textPosition=CGPoint(x:x,y:y)
            CTLineDraw(CTLineCreateWithAttributedString(NSAttributedString(string:s,attributes:attrs)),c)
        }
        label("kintv","AvenirNext-DemiBold",110,308,160,-1,0xf7fbff)
        label("LITE","AvenirNext-DemiBold",31,317,105,10,0x99daff)
    }
    try NSBitmapImageRep(cgImage:c.makeImage()!).representation(using:.png,properties:[:])!.write(to:URL(fileURLWithPath:file))
}
let out=CommandLine.arguments[1]
try render(out+"/kintv_icon.png",512,false)
try render(out+"/kintv_banner.png",640,true)
