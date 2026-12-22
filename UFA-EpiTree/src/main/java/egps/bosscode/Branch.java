package egps.bosscode;

import java.util.List;

public interface Branch{
	
	// ArrayList<Mutation> listedMuts = (ArrayList<Mutation>)(branch.getUserObject());
	public void   setUserObject(List<Mutation> obj);
    public List<Mutation> getUserObject();
    
//    public int getNumOfSNPs();
//    public int getNumOfInsDels();
//    
//    public void setNumOfSNPs(int num);
//    public void setNumOfInsDels(int num);
	
    public void   clear();
    public void   setLength(double length);
    public double getLength();
    public void   setWeight(double weight);
    public double getWeight();
    
    public void   setSize(int size);
    public int    getSize();
    
    public void   setName(String name);
    public String getName();
    
    public boolean isUsed();
    public void markUsed(boolean option);
}