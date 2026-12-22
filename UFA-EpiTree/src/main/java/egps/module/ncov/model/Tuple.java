package egps.module.ncov.model;

public class Tuple <E>{
	E element;
	
	
	public Tuple(E element) {
		this.element = element;
	}

	public void setElement(E element) {
		this.element = element;
	}
	
	public E getElement() {
		return element;
	}
}
