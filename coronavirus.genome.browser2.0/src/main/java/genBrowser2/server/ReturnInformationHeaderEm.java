package genBrowser2.server;

public enum ReturnInformationHeaderEm {
	SUCCESS{
		@Override
		public String getInforHeader() {
			return "Success";
		}
	},
	ERROR{
		@Override
		public String getInforHeader() {
			return "Error:";
		}
	},
	WARNING{
		@Override
		public String getInforHeader() {
			return "Warning:";
		}
	},
	MESSAGE{
		@Override
		public String getInforHeader() {
			return "Message:";
		}
	};
	
	public abstract String getInforHeader();

}
