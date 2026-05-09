package com.crypto.util;


import java.util.Locale;

public final class NumberFormatUtil {

    private NumberFormatUtil() {}

    public static String fmt(double v, int scale) {String v1=v+"";
    	try {
			if((v1).contains("."))
				  return String.format(Locale.US, "%." + scale + "f", v);
			else 
				return v1;
		} catch (Exception e) {
			// TODO Auto-generated catch block
			e.printStackTrace();
			return v1;
		}
    }
      
   

    public static String fmt(double v) {	String v1=v+"";
    	try {
    	
			if((v1).contains("."))
			return String.format(Locale.US, "%.8f", v);
			else 
				return v+"";
		} catch (Exception e) {
			// TODO Auto-generated catch block
			//e.printStackTrace();
			return v1;
		}
    }

	public static String fmtQty(double v) {String v1=v+"";
	  	try {
	    	
				if((v1).contains("."))
				return String.format(Locale.US, "%.8f", v);
				else 
					return v+"";
			} catch (Exception e) {
				// TODO Auto-generated catch block
				e.printStackTrace();
				return v1;
			}
	}
}