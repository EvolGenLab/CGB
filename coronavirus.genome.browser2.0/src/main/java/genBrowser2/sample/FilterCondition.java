package genBrowser2.sample;

import genBrowser2.model.minimalism.MinimalismNode;

/**
 * 这个接口用来表示用户过滤操作。 用户过滤实际上是指定需要保留什么样的节点
 * 
 * @author yudalang
 */
public interface FilterCondition {

	boolean keepNode(MinimalismNode node);
}
