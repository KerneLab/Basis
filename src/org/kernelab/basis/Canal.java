package org.kernelab.basis;

import java.io.Serializable;
import java.lang.reflect.Array;
import java.lang.reflect.Field;
import java.math.BigDecimal;
import java.math.BigInteger;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.Comparator;
import java.util.Enumeration;
import java.util.HashSet;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import java.util.NoSuchElementException;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import org.kernelab.basis.JSON.JSAN;
import org.kernelab.basis.JSON.Pair;

public class Canal<D> implements Iterable<D>
{
	public static abstract class AbstractAggregator<I, O> implements Aggregator<I, O>
	{
		private Expr<I, ?>[]		partBy;

		private Expr<I, ?>[]		orderBy;

		private boolean				byRows	= true;

		private Mapper<I, Number>[]	between;

		private Object				alias;

		@Override
		public Object as()
		{
			return alias;
		}

		@Override
		public AbstractAggregator<I, O> as(Object alias)
		{
			this.alias = alias;
			return this;
		}

		@Override
		public Mapper<? super I, ? extends Number>[] between()
		{
			return between;
		}

		@SuppressWarnings("unchecked")
		@Override
		public Aggregator<I, O> between(Mapper<? super I, Number> a, Mapper<? super I, Number> b)
		{
			this.between = new Mapper[] { a, b };
			return this;
		}

		@SuppressWarnings("unchecked")
		@Override
		public O express(int pos, Object gather, I[] rows, int winFrom, int winTo) throws Exception
		{
			return (O) gather;
		}

		@Override
		public Object gather(Object acc, I[] rows, int levelFrom, int levelTo) throws Exception
		{
			return acc;
		}

		@Override
		public Object initial() throws Exception
		{
			return null;
		}

		@Override
		public boolean isByRows()
		{
			return byRows;
		}

		@SuppressWarnings("unchecked")
		@Override
		public Expr<? super I, ?>[] orderBy()
		{
			return orderBy != null && orderBy.length > 0 ? orderBy : new Expr[] { NULL };
		}

		@SuppressWarnings({ "rawtypes", "unchecked" })
		@Override
		public Aggregator<I, O> orderBy(final Mapper<? super I, ? extends Comparable> key)
		{
			this.orderBy = key != null ? new Expr[] { key instanceof Expr ? (Expr) key : new Expr()
			{
				@Override
				public Object map(Object el) throws Exception
				{
					return key.map((I) el);
				}
			} } : null;
			return this;
		}

		@SuppressWarnings({ "rawtypes", "unchecked" })
		@Override
		public Aggregator<I, O> orderBy(final Mapper<? super I, ? extends Comparable>... keys)
		{
			if (keys != null)
			{
				this.orderBy = new Expr[keys.length];
				for (int i = 0; i < keys.length; i++)
				{
					final Mapper<? super I, ? extends Comparable> key = keys[i];
					this.orderBy[i] = key instanceof Expr ? (Expr) key : new Expr()
					{
						@Override
						public Object map(Object el) throws Exception
						{
							return key.map((I) el);
						}
					};
				}
			}
			else
			{
				this.orderBy = null;
			}
			return this;
		}

		@SuppressWarnings("unchecked")
		@Override
		public Expr<? super I, ?>[] partBy()
		{
			return partBy != null && partBy.length > 0 ? partBy : new Expr[] { NULL };
		}

		@SuppressWarnings({ "rawtypes", "unchecked" })
		@Override
		public Aggregator<I, O> partBy(final Mapper<? super I, ? extends Comparable> key)
		{
			this.partBy = key != null ? new Expr[] { key instanceof Expr ? (Expr) key : new Expr()
			{
				@Override
				public Object map(Object el) throws Exception
				{
					return key.map((I) el);
				}
			} } : null;
			return this;
		}

		@SuppressWarnings({ "rawtypes", "unchecked" })
		@Override
		public Aggregator<I, O> partBy(Mapper<? super I, ? extends Comparable>... keys)
		{
			if (keys != null)
			{
				this.partBy = new Expr[keys.length];
				for (int i = 0; i < keys.length; i++)
				{
					final Mapper<? super I, ? extends Comparable> key = keys[i];
					this.partBy[i] = key instanceof Expr ? (Expr) key : new Expr()
					{
						@Override
						public Object map(Object el) throws Exception
						{
							return key.map((I) el);
						}
					};
				}
			}
			else
			{
				this.partBy = null;
			}
			return this;
		}

		@Override
		public Aggregator<I, O> range()
		{
			this.byRows = false;
			return this;
		}

		@Override
		public Aggregator<I, O> rows()
		{
			this.byRows = true;
			return this;
		}

		@Override
		public Object update(Object gather, I[] rows, int winFrom, int winTo) throws Exception
		{
			return gather;
		}
	}

	protected static abstract class AbstractPond<U, D> implements Pond<U, D>
	{
		private boolean			begun	= false;

		protected Pond<?, U>	up;

		@Override
		public void close() throws Exception
		{
			if (upstream() != null)
			{
				upstream().close();
			}
		}

		@Override
		public void end() throws Exception
		{
			this.close();
		}

		@Override
		public boolean hasBegun()
		{
			return begun;
		}

		@Override
		public abstract boolean hasNext();

		@Override
		public abstract D next();

		@Override
		public void remove()
		{
			throw new UnsupportedOperationException();
		}

		@Override
		public void setBegun()
		{
			this.begun = true;
		}

		@Override
		public Pond<?, U> upstream()
		{
			return up;
		}

		@Override
		public void upstream(Pond<?, U> up)
		{
			this.up = up;
		}
	}

	protected static abstract class AbstractTerminal<E, T> extends AbstractPond<E, E> implements Terminal<E, T>
	{
		@Override
		public boolean hasNext()
		{
			return false;
		}

		@Override
		public E next()
		{
			return null;
		}
	}

	public static interface Action<E>
	{
		public void action(E el) throws Exception;
	}

	/**
	 * initial -> gather -> update -> express
	 * 
	 * @param <O>
	 */
	public static interface Aggregator<I, O> extends Window<I>
	{
		public Object as();

		public Aggregator<I, O> as(Object alias);

		public Aggregator<I, O> between(Mapper<? super I, Number> a, Mapper<? super I, Number> b);

		public O express(int pos, Object gather, I[] rows, int winFrom, int winTo) throws Exception;

		public Object gather(Object buf, I[] rows, int levelFrom, int levelTo) throws Exception;

		public Object initial() throws Exception;

		@SuppressWarnings("rawtypes")
		public Aggregator<I, O> orderBy(Mapper<? super I, ? extends Comparable> key);

		@SuppressWarnings("rawtypes")
		public Aggregator<I, O> orderBy(Mapper<? super I, ? extends Comparable>... keys);

		@SuppressWarnings("rawtypes")
		public Aggregator<I, O> partBy(Mapper<? super I, ? extends Comparable> key);

		@SuppressWarnings("rawtypes")
		public Aggregator<I, O> partBy(Mapper<? super I, ? extends Comparable>... keys);

		public Aggregator<I, O> range();

		public Aggregator<I, O> rows();

		public Object update(Object gather, I[] rows, int winFrom, int winTo) throws Exception;
	}

	public static class ArrayCanal extends Canal<Object[]>
	{
		public static <T extends Comparable<T>> Expr<Object[], T> $(final int idx)
		{
			return new Expr<Object[], T>()
			{
				@SuppressWarnings("unchecked")
				@Override
				public T map(Object[] el) throws Exception
				{
					return (T) el[idx];
				}
			};
		}

		@Override
		public ArrayCanal cache()
		{
			return super.cache().toArrays();
		}

		@Override
		public ArrayCanal distinct()
		{
			return this.distinct(ArrayRow.EQL);
		}

		@Override
		public ArrayCanal distinct(HashedEquality<? super Object[]> eql)
		{
			return super.distinct(eql).toArrays();
		}

		@Override
		public ArrayCanal distinct(Mapper<? super Object[], ?> xtr)
		{
			return super.distinct(xtr).toArrays();
		}

		@Override
		public ArrayCanal filter(Filter<? super Object[]> pred)
		{
			return super.filter(pred).toArrays();
		}

		@Override
		public ArrayCanal intersection(Canal<? extends Object[]> that)
		{
			return this.intersection(that, ArrayRow.EQL);
		}

		@Override
		public ArrayCanal intersection(Canal<? extends Object[]> that, HashedEquality<? super Object[]> cmp)
		{
			return super.intersection(that, cmp).toArrays();
		}

		@Override
		public ArrayCanal intersection(Canal<? extends Object[]> that, Mapper<? super Object[], ?> xtr)
		{
			return super.intersection(that, xtr).toArrays();
		}

		@Override
		public ArrayCanal limit(int limit)
		{
			return super.limit(limit).toArrays();
		}

		@Override
		public ArrayCanal peek(Action<? super Object[]> action)
		{
			return super.peek(action).toArrays();
		}

		public ArrayCanal pivot(Mapper<Object[], ?>[] restKeys, final Mapper<Object[], ?> forItem,
				final Collection<Object> inList, final Aggregator<?, ?>... aggrs)
		{
			return super.pivot(new Mapper<Object[], Object[]>()
			{
				@Override
				public Object[] map(Object[] el) throws Exception
				{
					Object[] res = new Object[1 + 2 * 1];
					System.arraycopy(el, 0, res, 0, el.length);
					return res;
				}
			}, new PivotResultSetter<Object[]>()
			{
				@Override
				public void set(Object[] row, int rests, int inIdx, Object inItem, int aggIdx, Aggregator<?, ?>[] aggrs,
						Object value)
				{
					row[rests + inIdx * aggrs.length + aggIdx] = value;
				}
			}, restKeys, forItem, inList, aggrs).toArrays();
		}

		@Override
		public ArrayCanal reverse()
		{
			return super.reverse().toArrays();
		}

		@Override
		public ArrayCanal skip(int offset)
		{
			return super.skip(offset).toArrays();
		}

		@Override
		@SuppressWarnings("rawtypes")
		public ArrayCanal sortBy(Mapper<? super Object[], Comparable> cmp)
		{
			return super.sortBy(cmp).toArrays();
		}

		@Override
		@SuppressWarnings("rawtypes")
		public ArrayCanal sortBy(Mapper<? super Object[], Comparable>... cmps)
		{
			return super.sortBy(cmps).toArrays();
		}

		@Override
		public ArrayCanal sortBy(Object... orders)
		{
			return super.sortBy(orders).toArrays();
		}

		@Override
		public ArrayCanal sortWith()
		{
			return super.sortWith().toArrays();
		}

		@Override
		public ArrayCanal sortWith(boolean ascend)
		{
			return super.sortWith(ascend).toArrays();
		}

		@Override
		public ArrayCanal sortWith(Comparator<? super Object[]> cmp)
		{
			return super.sortWith(cmp).toArrays();
		}

		@Override
		public ArrayCanal sortWith(Comparator<? super Object[]> cmp, boolean ascend)
		{
			return super.sortWith(cmp, ascend).toArrays();
		}

		@Override
		public ArrayCanal subtract(Canal<? extends Object[]> that)
		{
			return this.subtract(that, ArrayRow.EQL);
		}

		@Override
		public ArrayCanal subtract(Canal<? extends Object[]> that, HashedEquality<? super Object[]> cmp)
		{
			return super.subtract(that, cmp).toArrays();
		}

		@Override
		public ArrayCanal subtract(Canal<? extends Object[]> that, Mapper<? super Object[], ?> xtr)
		{
			return super.subtract(that, xtr).toArrays();
		}

		@Override
		public ArrayCanal uncache()
		{
			return super.uncache().toArrays();
		}

		@Override
		public ArrayCanal union(Canal<? extends Object[]> that)
		{
			return super.union(that).toArrays();
		}

		public ArrayCanal window(final Aggregator<Object[], ?>... aggrs)
		{
			return super.window(new StatefulMapper<Object[], Aggregator<Object[], ?>[], Object[]>()
			{
				@Override
				public Object[] map(Object[] el, Aggregator<Object[], ?>[] st) throws Exception
				{
					Object[] dst = (Object[]) Array.newInstance(Object.class, el.length + st.length);
					System.arraycopy(el, 0, dst, 0, el.length);
					return dst;
				}
			}, new WindowFunctionResultSetter<Object[]>()
			{
				@Override
				public void set(Object[] row, int idx, Aggregator<Object[], ?> agg, Object res) throws Exception
				{
					row[row.length - aggrs.length + idx] = res;
				}
			}, aggrs).toArrays();
		}
	}

	public static class ArrayRow
	{
		public static final HashedEquality<Object[]>	EQL	= new HashedEquality<Object[]>()
															{
																@Override
																public boolean equals(Object[] a, Object[] b)
																{
																	return Tools.equals(a, b);
																}

																@Override
																public int hashCode(Object[] obj)
																{
																	return Tools.hashCode(obj);
																}
															};

		public final Object[]							row;

		public ArrayRow(Object... row)
		{
			this.row = row;
		}

		@Override
		public boolean equals(Object obj)
		{
			if (this == obj)
			{
				return true;
			}
			if (obj == null)
			{
				return false;
			}
			if (!(obj instanceof ArrayRow))
			{
				return false;
			}
			ArrayRow oth = (ArrayRow) obj;
			return Tools.equals(this.row, oth.row);
		}

		@Override
		public int hashCode()
		{
			return Tools.hashCode(row);
		}

		@Override
		public String toString()
		{
			return this.values().toString(", ", "(", ")");
		}

		public Canal<Object> values()
		{
			return Canal.of(row);
		}
	}

	protected static class CacheOp<D> implements Converter<D, D>
	{
		protected final ArrayList<D>	cache	= new ArrayList<D>();

		protected final Pond<D, D>		pond	= new CachePond<D>(cache);

		@Override
		public Pond<D, D> newPond()
		{
			if (pond.upstream() == null)
			{
				return pond;
			}
			else
			{
				Pond<D, D> p = new CachePond<D>(cache);
				p.upstream(pond.upstream());
				return p;
			}
		}
	}

	protected static class CachePond<D> extends AbstractPond<D, D>
	{
		protected final ArrayList<D>	cache;

		protected int					index;

		public CachePond(ArrayList<D> cache)
		{
			this.cache = cache;
		}

		@Override
		public void begin() throws Exception
		{
			this.index = 0;
		}

		@Override
		public boolean hasNext()
		{
			return index < cache.size() || upstream().hasNext();
		}

		@Override
		public D next()
		{
			if (index < cache.size())
			{
				return cache.get(index++);
			}
			else
			{
				D next = upstream().next();
				cache.add(next);
				index++;
				return next;
			}
		}

		@Override
		public void upstream(Pond<?, D> up)
		{
			if (this.up == null)
			{
				this.up = up;
			}
		}
	}

	protected static class CartesianOp<A, B> implements Converter<A, Tuple2<A, B>>
	{
		protected final Canal<B> that;

		public CartesianOp(Canal<B> that)
		{
			if (that == null)
			{
				throw new NullPointerException();
			}
			this.that = that;
		}

		@Override
		public Pond<A, Tuple2<A, B>> newPond()
		{
			return new CartesianPond<A, B>(that);
		}
	}

	protected static class CartesianPond<A, B> extends Dam<A, B, Tuple2<A, B>>
	{
		private Pond<?, B>	there;

		private A			left;

		public CartesianPond(Canal<B> that)
		{
			super(that);
		}

		@Override
		public void begin()
		{
		}

		@Override
		public boolean hasNext()
		{
			while (there == null || !there.hasNext())
			{
				if (!upstream().hasNext())
				{
					return false;
				}
				else
				{
					left = upstream().next();
					there = that.build();
				}
			}
			return true;
		}

		@Override
		public Tuple2<A, B> next()
		{
			return Tuple.of(left, there.next());
		}
	}

	public static class CastMapper<F, T> implements Mapper<F, T>
	{
		@SuppressWarnings("unchecked")
		@Override
		public T map(F el)
		{
			return (T) el;
		}
	}

	protected static class CollectAsMapOp<E, K, V> implements Evaluator<E, Map<K, V>>
	{
		protected final Map<K, V>		result;

		protected final Mapper<E, K>	kop;

		protected final Mapper<E, V>	vop;

		public CollectAsMapOp(Map<K, V> result, Mapper<E, K> kop, Mapper<E, V> vop)
		{
			this.result = result != null ? result : new LinkedHashMap<K, V>();
			this.kop = kop != null ? kop : new DefaultKop<E, K>();
			this.vop = vop != null ? vop : new DefaultVop<E, V>();
		}

		@Override
		public Terminal<E, Map<K, V>> newPond()
		{
			return new AbstractTerminal<E, Map<K, V>>()
			{
				@Override
				public void begin() throws Exception
				{
					try
					{
						E el = null;
						while (upstream().hasNext())
						{
							el = upstream().next();
							result.put(kop.map(el), vop.map(el));
						}
					}
					finally
					{
						try
						{
							this.end();
						}
						catch (Exception e)
						{
						}
					}
				}

				@Override
				public Map<K, V> get()
				{
					return result;
				}
			};
		}
	}

	protected static class CollectOp<E> implements Evaluator<E, Collection<E>>
	{
		protected final Collection<E> result;

		public CollectOp(Collection<E> result)
		{
			this.result = result;
		}

		@Override
		public Terminal<E, Collection<E>> newPond()
		{
			return new Desilter<E>()
			{
				@Override
				protected Collection<E> newSediment()
				{
					return result == null ? super.newSediment() : result;
				}

				@Override
				protected void settle()
				{
					while (upstream().hasNext())
					{
						sediment.add(upstream().next());
					}
				}
			};
		}
	}

	protected static interface Converter<U, D> extends Operator<U, D>
	{
	}

	protected static class CountByKeyOp<E, K> implements Evaluator<E, Map<K, Integer>>
	{
		protected final Map<K, Integer>	result;

		protected final Mapper<E, K>	kop;

		public CountByKeyOp(Map<K, Integer> result, Mapper<E, K> kop)
		{
			this.result = result != null ? result : new LinkedHashMap<K, Integer>();
			this.kop = kop != null ? kop : new DefaultKop<E, K>();
		}

		@Override
		public Terminal<E, Map<K, Integer>> newPond()
		{
			return new AbstractTerminal<E, Map<K, Integer>>()
			{
				@Override
				public void begin() throws Exception
				{
					try
					{
						K key = null;
						while (upstream().hasNext())
						{
							key = kop.map(upstream().next());
							if (!result.containsKey(key))
							{
								result.put(key, 1);
							}
							else
							{
								result.put(key, result.get(key) + 1);
							}
						}
					}
					finally
					{
						try
						{
							this.end();
						}
						catch (Exception e)
						{
						}
					}
				}

				@Override
				public Map<K, Integer> get()
				{
					return result;
				}
			};
		}
	}

	protected static class CountByValueOp<E> implements Evaluator<E, Map<E, Integer>>
	{
		protected final Map<E, Integer> result;

		public CountByValueOp(Map<E, Integer> result)
		{
			this.result = result == null ? new LinkedHashMap<E, Integer>() : result;
		}

		@Override
		public Terminal<E, Map<E, Integer>> newPond()
		{
			return new AbstractTerminal<E, Map<E, Integer>>()
			{
				@Override
				public void begin()
				{
					try
					{
						E val = null;
						while (upstream().hasNext())
						{
							val = upstream().next();
							if (!result.containsKey(val))
							{
								result.put(val, 1);
							}
							else
							{
								result.put(val, result.get(val) + 1);
							}
						}
					}
					finally
					{
						try
						{
							this.end();
						}
						catch (Exception e)
						{
						}
					}
				}

				@Override
				public Map<E, Integer> get()
				{
					return result;
				}
			};
		}
	}

	protected static class CountLongOp<E> implements Evaluator<E, Long>
	{
		@Override
		public Terminal<E, Long> newPond()
		{
			return new CountLongPond<E>();
		}
	}

	protected static class CountLongPond<E> extends AbstractTerminal<E, Long>
	{
		protected long count = 0;

		@Override
		public void begin()
		{
			try
			{
				while (upstream().hasNext())
				{
					upstream().next();
					count++;
				}
			}
			finally
			{
				try
				{
					this.end();
				}
				catch (Exception e)
				{
				}
			}
		}

		@Override
		public Long get()
		{
			return count;
		}
	}

	protected static class CountOp<E> implements Evaluator<E, Integer>
	{
		@Override
		public Terminal<E, Integer> newPond()
		{
			return new CountPond<E>();
		}
	}

	protected static class CountPond<E> extends AbstractTerminal<E, Integer>
	{
		protected int count = 0;

		@Override
		public void begin()
		{
			try
			{
				while (upstream().hasNext())
				{
					upstream().next();
					count++;
				}
			}
			finally
			{
				try
				{
					this.end();
				}
				catch (Exception e)
				{
				}
			}
		}

		@Override
		public Integer get()
		{
			return count;
		}
	}

	protected static abstract class Creek<U, D> extends AbstractPond<U, D>
	{
		@Override
		public void begin()
		{
		}

		@Override
		public boolean hasNext()
		{
			return upstream().hasNext();
		}
	}

	protected static abstract class Dam<A, B, C> extends AbstractPond<A, C>
	{
		protected final Canal<B> that;

		public Dam(Canal<B> that)
		{
			this.that = that;
		}
	}

	protected static class DefaultComparator<E> implements Comparator<E>
	{
		@SuppressWarnings("unchecked")
		@Override
		public int compare(E o1, E o2)
		{
			return ((Comparable<E>) o1).compareTo(o2);
		}
	}

	public static class DefaultKop<E, K> implements Mapper<E, K>
	{
		@SuppressWarnings("unchecked")
		@Override
		public K map(E data)
		{
			return data == null ? null : ((Tuple2<K, ?>) data)._1;
		}
	}

	public static class DefaultVop<E, V> implements Mapper<E, V>
	{
		@SuppressWarnings("unchecked")
		@Override
		public V map(E data)
		{
			return data == null ? null : ((Tuple2<?, V>) data)._2;
		}
	}

	protected static abstract class Desilter<E> extends Heaper<E> implements Terminal<E, Collection<E>>
	{
		@Override
		public Collection<E> get()
		{
			return sediment;
		}

		@Override
		protected Collection<E> newSediment()
		{
			return new ArrayList<E>();
		}
	}

	protected static class DistinctOp<E> implements Converter<E, E>
	{
		protected final HashedEquality<? super E> eql;

		public DistinctOp(HashedEquality<? super E> eql)
		{
			this.eql = eql;
		}

		@Override
		public Pond<E, E> newPond()
		{
			return new Heaper<E>()
			{
				@Override
				protected Collection<E> newSediment()
				{
					if (eql != null)
					{
						return new WrappedLinkedHashSet<E>(eql);
					}
					else
					{
						return new LinkedHashSet<E>();
					}
				}

				@Override
				protected void settle()
				{
					while (upstream().hasNext())
					{
						sediment.add(upstream().next());
					}
				}
			};
		}
	}

	protected static class EmptySource<E> extends Source<E>
	{
		@Override
		public boolean hasNext()
		{
			return false;
		}

		@Override
		public E next()
		{
			throw new UnsupportedOperationException();
		}
	}

	protected static class EmptySourcer<E> implements Sourcer<E>
	{
		@Override
		public Source<E> newPond()
		{
			return new EmptySource<E>();
		}
	}

	public static class EnumerationIterator<E> implements Iterator<E>
	{
		protected final Enumeration<E> enumer;

		public EnumerationIterator(Enumeration<E> enumer)
		{
			if (enumer == null)
			{
				throw new NullPointerException();
			}
			this.enumer = enumer;
		}

		@Override
		public boolean hasNext()
		{
			return enumer.hasMoreElements();
		}

		@Override
		public E next()
		{
			return enumer.nextElement();
		}

		@Override
		public void remove()
		{
			throw new UnsupportedOperationException();
		}
	}

	protected static interface Evaluator<E, T> extends Operator<E, E>
	{
		@Override
		Terminal<E, T> newPond();
	}

	public static abstract class Expr<I, O extends Comparable<O>> implements Mapper<I, O>
	{
		private Object	alias		= null;

		private Boolean	asc			= null;

		private Boolean	nullsLast	= null;

		public Object as()
		{
			return alias;
		}

		public Expr<I, O> as(Object alias)
		{
			this.alias = alias;
			return this;
		}

		public Expr<I, O> asc()
		{
			this.asc = true;
			return this;
		}

		public Expr<I, O> desc()
		{
			this.asc = false;
			return this;
		}

		public int getFactor()
		{
			return isAscend() ? 1 : -1;
		}

		public boolean isAscend()
		{
			return asc == null || asc == true;
		}

		public boolean isNullsLast()
		{
			return nullsLast != null ? nullsLast : this.isAscend();
		}

		public Expr<I, O> nullsFirst()
		{
			this.nullsLast = false;
			return this;
		}

		public Expr<I, O> nullsLast()
		{
			this.nullsLast = true;
			return this;
		}
	}

	protected static class ExprComparator<I, O extends Comparable<O>> implements Comparator<I>
	{
		protected final Expr<I, O> expr;

		public ExprComparator(Expr<I, O> expr)
		{
			this.expr = expr;
		}

		@SuppressWarnings("unchecked")
		@Override
		public int compare(I o1, I o2)
		{
			try
			{
				Comparable<O> a = expr.map(o1), b = expr.map(o2);

				if (a == b)
				{
					return 0;
				}
				else if (a == null)
				{
					return expr.isNullsLast() ? 1 : -1;
				}
				else if (b == null)
				{
					return expr.isNullsLast() ? -1 : 1;
				}
				else
				{
					return a.compareTo((O) b) * expr.getFactor();
				}
			}
			catch (RuntimeException e)
			{
				throw e;
			}
			catch (Exception e)
			{
				throw new RuntimeException(e);
			}
		}
	}

	public static class Failure<E> implements Try<E>
	{
		public final Throwable cause;

		public Failure(Throwable cause)
		{
			this.cause = cause;
		}

		@Override
		public Try<E> filter(Filter<? super E> pred)
		{
			return this;
		}

		@SuppressWarnings("unchecked")
		@Override
		public <D> Try<D> flatMap(Mapper<? super E, ? extends Try<D>> mapper)
		{
			return (Try<D>) this;
		}

		@Override
		public <D> D fold(Mapper<Throwable, ? extends D> mapFail, Mapper<? super E, ? extends D> mapSucc)
		{
			try
			{
				return mapFail.map(cause);
			}
			catch (RuntimeException e)
			{
				throw e;
			}
			catch (Exception e)
			{
				throw new RuntimeException(e);
			}
		}

		@Override
		public void foreach(Action<? super E> action)
		{
		}

		@Override
		public E get() throws Exception
		{
			if (cause instanceof RuntimeException)
			{
				throw (RuntimeException) cause;
			}
			else if (cause instanceof Exception)
			{
				throw (Exception) cause;
			}
			else
			{
				throw new RuntimeException(cause);
			}
		}

		@Override
		public E get(Producer<Exception> raiser) throws Exception
		{
			if (raiser != null)
			{
				Exception ex = null;
				try
				{
					ex = raiser.produce();
				}
				catch (Exception e)
				{
					e.printStackTrace();
				}
				if (ex != null)
				{
					throw ex;
				}
			}
			return this.get();
		}

		@Override
		public boolean isFailure()
		{
			return true;
		}

		@Override
		public boolean isSuccess()
		{
			return false;
		}

		@SuppressWarnings("unchecked")
		@Override
		public <D> Try<D> map(Mapper<? super E, ? extends D> mapper)
		{
			return (Try<D>) this;
		}

		@Override
		public E or(E deft)
		{
			return deft;
		}

		@Override
		public E or(Producer<? extends E> deft)
		{
			try
			{
				return deft.produce();
			}
			catch (RuntimeException e)
			{
				throw e;
			}
			catch (Exception e)
			{
				throw new RuntimeException(e);
			}
		}

		@Override
		public Try<E> orElse(Producer<? extends Try<E>> deft)
		{
			try
			{
				return deft.produce();
			}
			catch (RuntimeException e)
			{
				throw e;
			}
			catch (Exception e)
			{
				throw new RuntimeException(e);
			}
		}

		@Override
		public Try<E> orElse(Try<E> deft)
		{
			return deft;
		}

		@Override
		public Try<E> recover(final Mapper<Throwable, ? extends E> recover)
		{
			try
			{
				return new Success<E>(recover.map(cause));
			}
			catch (Throwable e)
			{
				return new Failure<E>(e);
			}
		}

		@Override
		public Try<E> recoverWith(Mapper<Throwable, ? extends Try<E>> recover)
		{
			try
			{
				return recover.map(cause);
			}
			catch (Throwable e)
			{
				return new Failure<E>(e);
			}
		}

		@Override
		public Option<E> toOption()
		{
			return Option.none();
		}

		@Override
		public <D> Try<D> transform(Mapper<? super E, ? extends Try<D>> mapSucc,
				Mapper<Throwable, ? extends Try<D>> mapFail)
		{
			try
			{
				return mapFail.map(cause);
			}
			catch (RuntimeException e)
			{
				throw e;
			}
			catch (Exception e)
			{
				throw new RuntimeException(e);
			}
		}
	}

	protected static class FilterOp<E> implements Converter<E, E>
	{
		protected final Filter<? super E> filter;

		protected FilterOp(Filter<? super E> filter)
		{
			if (filter == null)
			{
				throw new NullPointerException();
			}
			this.filter = filter;
		}

		@Override
		public Pond<E, E> newPond()
		{
			return new Creek<E, E>()
			{
				private E next;

				@Override
				public boolean hasNext()
				{
					try
					{
						while (upstream().hasNext())
						{
							next = upstream().next();
							if (filter.filter(next))
							{
								return true;
							}
						}
						return false;
					}
					catch (RuntimeException e)
					{
						throw e;
					}
					catch (Exception e)
					{
						throw new RuntimeException(e);
					}
				}

				@Override
				public E next()
				{
					return next;
				}
			};
		}
	}

	protected static class FirstOp<E> implements Evaluator<E, Option<E>>
	{
		protected final Filter<? super E> filter;

		public FirstOp(Filter<? super E> filter)
		{
			if (filter == null)
			{
				throw new NullPointerException();
			}
			this.filter = filter;
		}

		@Override
		public Terminal<E, Option<E>> newPond()
		{
			return new AbstractTerminal<E, Option<E>>()
			{
				private boolean	found	= false;

				private E		result;

				@Override
				public void begin() throws Exception
				{
					try
					{
						while (upstream().hasNext())
						{
							if (filter.filter(result = upstream().next()))
							{
								found = true;
								break;
							}
						}
					}
					finally
					{
						try
						{
							this.end();
						}
						catch (Exception e)
						{
						}
					}
				}

				@Override
				public Option<E> get()
				{
					return found ? Canal.some(result) : Canal.<E> none();
				}
			};
		}
	}

	protected static class FlatMapOp<I, O> implements Converter<I, O>
	{
		protected final Mapper<? super I, ? extends Iterable<? extends O>> mapper;

		public FlatMapOp(Mapper<? super I, ? extends Iterable<? extends O>> mapper)
		{
			if (mapper == null)
			{
				throw new NullPointerException();
			}
			this.mapper = mapper;
		}

		@Override
		public Pond<I, O> newPond()
		{
			return new Creek<I, O>()
			{
				private Iterator<? extends O> iter;

				@Override
				public boolean hasNext()
				{
					if (iter != null && iter.hasNext())
					{
						return true;
					}
					try
					{
						while (upstream().hasNext())
						{
							iter = mapper.map(upstream().next()).iterator();
							if (iter.hasNext())
							{
								return true;
							}
						}
						return false;
					}
					catch (RuntimeException e)
					{
						throw e;
					}
					catch (Exception e)
					{
						throw new RuntimeException(e);
					}
				}

				@Override
				public O next()
				{
					return iter.next();
				}
			};
		}
	}

	protected static class FoldOp<E, R> implements Evaluator<E, R>
	{
		private R						result;

		protected final Reducer<E, R>	folder;

		public FoldOp(R init, Reducer<E, R> folder)
		{
			if (folder == null)
			{
				throw new NullPointerException();
			}
			this.result = init;
			this.folder = folder;
		}

		@Override
		public Terminal<E, R> newPond()
		{
			return new AbstractTerminal<E, R>()
			{
				@Override
				public void begin() throws Exception
				{
					try
					{
						while (upstream().hasNext())
						{
							result = folder.reduce(result, upstream().next());
						}
					}
					finally
					{
						try
						{
							this.end();
						}
						catch (Exception e)
						{
						}
					}
				}

				@Override
				public R get()
				{
					return result;
				}
			};
		}
	}

	protected static class FoldUntilOp<E, R> implements Evaluator<E, Option<R>>
	{
		protected final Producer<R>		init;

		protected final Reducer<E, R>	folder;

		protected final Filter<R>		until;

		private R						result;

		public FoldUntilOp(Producer<R> init, Reducer<E, R> folder, Filter<R> until)
		{
			if (init == null || folder == null)
			{
				throw new NullPointerException();
			}
			this.init = init;
			this.folder = folder;
			this.until = until;
		}

		@Override
		public Terminal<E, Option<R>> newPond()
		{
			return new AbstractTerminal<E, Option<R>>()
			{
				private boolean	empty	= true;

				private boolean	meet	= false;

				@Override
				public void begin() throws Exception
				{
					try
					{
						meet = until == null;
						while (upstream().hasNext())
						{
							if (empty)
							{
								empty = false;
								result = init.produce();
							}
							result = folder.reduce(result, upstream().next());
							if (until != null && until.filter(result))
							{
								meet = true;
								break;
							}
						}
					}
					finally
					{
						try
						{
							this.end();
						}
						catch (Exception e)
						{
						}
					}
				}

				@Override
				public Option<R> get()
				{
					return meet && !empty ? Canal.some(result) : Canal.<R> none();
				}
			};
		}
	}

	protected static class ForallOp<E> implements Evaluator<E, Boolean>
	{
		protected final Filter<? super E>	cond;

		protected final boolean				allowEmpty;

		public ForallOp(Filter<? super E> cond, boolean allowEmpty)
		{
			if (cond == null)
			{
				throw new NullPointerException();
			}
			this.cond = cond;
			this.allowEmpty = allowEmpty;
		}

		@Override
		public Terminal<E, Boolean> newPond()
		{
			return new ForallPond<E>(cond, allowEmpty);
		}
	}

	protected static class ForallPond<E> extends AbstractTerminal<E, Boolean>
	{
		protected final Filter<? super E>	cond;

		protected final boolean				allowEmpty;

		protected boolean					meet	= false;

		public ForallPond(Filter<? super E> cond, boolean allowEmpty)
		{
			this.cond = cond;
			this.allowEmpty = allowEmpty;
		}

		@Override
		public void begin() throws Exception
		{
			try
			{
				if (allowEmpty)
				{
					while (upstream().hasNext())
					{
						if (!cond.filter(upstream().next()))
						{
							return;
						}
					}
				}
				else
				{
					boolean empty = true;
					while (upstream().hasNext())
					{
						empty = false;
						if (!cond.filter(upstream().next()))
						{
							return;
						}
					}
					if (empty)
					{
						return;
					}
				}
				meet = true;
			}
			finally
			{
				try
				{
					this.end();
				}
				catch (Exception e)
				{
				}
			}
		}

		@Override
		public Boolean get()
		{
			return meet;
		}
	}

	protected static class ForeachOp<E> implements Evaluator<E, Void>
	{
		protected final Action<? super E> action;

		public ForeachOp(Action<? super E> action)
		{
			if (action == null)
			{
				throw new NullPointerException();
			}
			this.action = action;
		}

		@Override
		public Terminal<E, Void> newPond()
		{
			return new ForeachPond<E>(action);
		}
	}

	protected static class ForeachPond<E> extends AbstractTerminal<E, Void>
	{
		protected final Action<? super E> action;

		public ForeachPond(Action<? super E> action)
		{
			this.action = action;
		}

		@Override
		public void begin() throws Exception
		{
			try
			{
				while (upstream().hasNext())
				{
					action.action(upstream().next());
				}
			}
			finally
			{
				try
				{
					this.end();
				}
				catch (Exception e)
				{
					e.printStackTrace();
				}
			}
		}

		@Override
		public Void get()
		{
			return null;
		}
	}

	protected static class FullJoiner<L, R, K, U, V> extends Joiner<L, R, K, U, V, Option<U>, Option<V>>
	{
		public FullJoiner(Canal<R> that, Mapper<L, K> kol, Mapper<R, K> kor, Mapper<L, U> vol, Mapper<R, V> vor)
		{
			super(that, kol, kor, vol, vor);
		}

		@Override
		protected Set<K> keys(Set<K> left, Set<K> right)
		{
			return (Set<K>) Canal.of(left).union(Canal.of(right)).collect(new LinkedHashSet<K>());
		}

		@Override
		protected boolean needLeft(boolean isEmpty)
		{
			return true;
		}

		@Override
		protected boolean needRight(boolean isEmpty)
		{
			return true;
		}

		@Override
		protected Option<U> valLeft()
		{
			return Option.none();
		}

		@Override
		protected Option<U> valLeft(U u)
		{
			return Option.some(u);
		}

		@Override
		protected Option<V> valRight()
		{
			return Canal.none();
		}

		@Override
		protected Option<V> valRight(V v)
		{
			return Option.some(v);
		}
	}

	protected static class FullJoinOp<L, R, K, U, V> extends JoinOp<L, R, K, U, V>
			implements Converter<L, Tuple2<K, Tuple2<Option<U>, Option<V>>>>
	{
		public FullJoinOp(Canal<R> that, Mapper<L, K> kol, Mapper<R, K> kor, Mapper<L, U> vol, Mapper<R, V> vor)
		{
			super(that, kol, kor, vol, vor);
		}

		@Override
		public Pond<L, Tuple2<K, Tuple2<Option<U>, Option<V>>>> newPond()
		{
			return new FullJoiner<L, R, K, U, V>(that, kol, kor, vol, vor);
		}
	}

	protected static class GeneratedSource<E> extends Source<E>
	{
		protected final Producer<E> generator;

		public GeneratedSource(Producer<E> generator)
		{
			this.generator = generator;
		}

		@Override
		public void close() throws Exception
		{
			if (generator instanceof Closeable)
			{
				((Closeable) generator).close();
			}
		}

		@Override
		public boolean hasNext()
		{
			return true;
		}

		@Override
		public E next()
		{
			try
			{
				return generator.produce();
			}
			catch (RuntimeException e)
			{
				throw e;
			}
			catch (Exception e)
			{
				throw new RuntimeException(e);
			}
		}
	}

	protected static class GeneratedSourcer<E> implements Sourcer<E>
	{
		protected final Producer<E> generator;

		public GeneratedSourcer(Producer<E> generator)
		{
			if (generator == null)
			{
				throw new NullPointerException();
			}
			this.generator = generator;
		}

		@Override
		public Source<E> newPond()
		{
			return new GeneratedSource<E>(generator);
		}
	}

	protected static class GroupByOp<E, K, V> implements Converter<E, Tuple2<K, Canal<V>>>
	{
		protected final Mapper<E, K>	kop;

		protected final Mapper<E, V>	vop;

		public GroupByOp(Mapper<E, K> kop, Mapper<E, V> vop)
		{
			if (kop == null || vop == null)
			{
				throw new NullPointerException();
			}
			this.kop = kop;
			this.vop = vop;
		}

		@Override
		public Pond<E, Tuple2<K, Canal<V>>> newPond()
		{
			return new Grouper<E, K, V>(kop, vop);
		}
	}

	protected static class Grouper<E, K, V> extends AbstractPond<E, Tuple2<K, Canal<V>>>
	{
		protected final Mapper<E, K>		kop;

		protected final Mapper<E, V>		vop;

		protected final Map<K, List<V>>		sediment;

		private Iterator<Entry<K, List<V>>>	iter;

		public Grouper(Mapper<E, K> kop, Mapper<E, V> vop)
		{
			this.kop = kop;
			this.vop = vop;
			this.sediment = new LinkedHashMap<K, List<V>>();
		}

		@Override
		public void begin() throws Exception
		{
			E el = null;
			K key = null;
			List<V> list = null;
			while (upstream().hasNext())
			{
				el = upstream().next();
				key = kop.map(el);
				if (!sediment.containsKey(key))
				{
					sediment.put(key, list = new ArrayList<V>());
				}
				else
				{
					list = sediment.get(key);
				}
				list.add(vop.map(el));
			}
			this.iter = sediment.entrySet().iterator();
		}

		@Override
		public boolean hasNext()
		{
			return iter.hasNext();
		}

		@Override
		public Tuple2<K, Canal<V>> next()
		{
			Entry<K, List<V>> entry = iter.next();
			return Tuple.<K, Canal<V>> of(entry.getKey(), Canal.of(entry.getValue()));
		}
	}

	protected static abstract class Heaper<E> extends AbstractPond<E, E>
	{
		protected final Collection<E>	sediment	= this.newSediment();

		private Iterator<E>				iter;

		@Override
		public void begin()
		{
			this.settle();
			this.iter = sediment.iterator();
		}

		@Override
		public boolean hasNext()
		{
			return iter.hasNext();
		}

		protected abstract Collection<E> newSediment();

		@Override
		public E next()
		{
			return iter.next();
		}

		protected abstract void settle();
	}

	protected static class IndexSource extends Source<Integer>
	{
		protected final int	begin;

		protected final int	until;

		protected final int	step;

		protected int		index;

		public IndexSource(int begin, int until, int step)
		{
			this.begin = begin;
			this.until = until;
			this.step = step;
			this.index = this.begin;
		}

		@Override
		public boolean hasNext()
		{
			if (begin < until)
			{
				return step > 0 && index < until;
			}
			else if (begin > until)
			{
				return step < 0 && index > until;
			}
			else
			{
				return false;
			}
		}

		@Override
		public Integer next()
		{
			try
			{
				return index;
			}
			finally
			{
				index += step;
			}
		}
	}

	protected static class IndexSourcer implements Sourcer<Integer>
	{
		protected final int	begin;

		protected final int	until;

		protected final int	step;

		public IndexSourcer(int total, Integer begin, Integer until, Integer step)
		{
			int a = begin == null ? Integer.MIN_VALUE : begin;
			int b = until == null ? Integer.MAX_VALUE : until;
			int c = step == null ? 1 : step;

			if (step != null)
			{
				if (begin == null)
				{
					a = step < 0 ? Integer.MAX_VALUE : 0;
				}
				if (until == null)
				{
					b = step < 0 ? Integer.MIN_VALUE : Integer.MAX_VALUE;
				}
			}

			if (a < 0)
			{
				a += total;
			}
			if (b < 0)
			{
				b += total;
			}

			if (step == null)
			{
				c = a > b ? -1 : 1;
			}

			if (c > 0)
			{
				a = Math.max(a, 0);
				b = Math.min(b, total);
			}
			else if (c < 0)
			{
				a = Math.min(a, total - 1);
				b = Math.max(b, -1);
			}
			else
			{
				c = 1;
				b = a;
			}

			this.begin = a;
			this.until = b;
			this.step = c;
		}

		@Override
		public Source<Integer> newPond()
		{
			return new IndexSource(begin, until, step);
		}
	}

	protected static class InnerJoiner<L, R, K, U, V> extends Joiner<L, R, K, U, V, U, V>
	{
		public InnerJoiner(Canal<R> that, Mapper<L, K> kol, Mapper<R, K> kor, Mapper<L, U> vol, Mapper<R, V> vor)
		{
			super(that, kol, kor, vol, vor);
		}

		@Override
		protected Set<K> keys(Set<K> left, Set<K> right)
		{
			return (Set<K>) Canal.of(left).intersection(Canal.of(right)).collect(new LinkedHashSet<K>());
		}

		@Override
		protected boolean needLeft(boolean isEmpty)
		{
			return !isEmpty;
		}

		@Override
		protected boolean needRight(boolean isEmpty)
		{
			return !isEmpty;
		}

		@Override
		protected U valLeft()
		{
			return null;
		}

		@Override
		protected U valLeft(U u)
		{
			return u;
		}

		@Override
		protected V valRight()
		{
			return null;
		}

		@Override
		protected V valRight(V v)
		{
			return v;
		}
	}

	protected static class InnerJoinOp<L, R, K, U, V> extends JoinOp<L, R, K, U, V>
			implements Converter<L, Tuple2<K, Tuple2<U, V>>>
	{
		public InnerJoinOp(Canal<R> that, Mapper<L, K> kol, Mapper<R, K> kor, Mapper<L, U> vol, Mapper<R, V> vor)
		{
			super(that, kol, kor, vol, vor);
		}

		@Override
		public Pond<L, Tuple2<K, Tuple2<U, V>>> newPond()
		{
			return new InnerJoiner<L, R, K, U, V>(that, kol, kor, vol, vor);
		}
	}

	protected static class IntersectionOp<E> implements Converter<E, E>
	{
		protected final Canal<E>					that;

		protected final HashedEquality<? super E>	eql;

		@SuppressWarnings("unchecked")
		public IntersectionOp(Canal<? extends E> that, HashedEquality<? super E> eql)
		{
			if (that == null)
			{
				throw new NullPointerException();
			}
			this.that = (Canal<E>) that;
			this.eql = eql;
		}

		@Override
		public Pond<E, E> newPond()
		{
			return new IntersectionPond<E>(that, eql);
		}
	}

	protected static class IntersectionPond<E> extends Dam<E, E, E>
	{
		protected final HashedEquality<? super E>	eql;

		private Set<E>								there;

		private E									here;

		public IntersectionPond(Canal<E> that, HashedEquality<? super E> eql)
		{
			super(that);
			this.eql = eql;
		}

		@Override
		public void begin()
		{
			there = (Set<E>) that.collect(eql == null ? new HashSet<E>() : new WrappedHashSet<E>(eql));
		}

		@Override
		public boolean hasNext()
		{
			while (upstream().hasNext())
			{
				here = upstream().next();
				if (there.contains(here))
				{
					return true;
				}
			}
			return false;
		}

		@Override
		public E next()
		{
			return here;
		}
	}

	protected static class InverseComparator<E> implements Comparator<E>
	{
		protected final Comparator<? super E> cmp;

		public InverseComparator(Comparator<? super E> cmp)
		{
			this.cmp = cmp;
		}

		@Override
		public int compare(E o1, E o2)
		{
			return cmp.compare(o2, o1);
		}
	}

	protected static class IterablePairSourcer<K, V> implements Sourcer<Entry<K, V>>
	{
		protected final Iterable<Entry<K, V>> iter;

		@SuppressWarnings("unchecked")
		public IterablePairSourcer(Iterable<?> iter)
		{
			if (iter == null)
			{
				throw new NullPointerException();
			}
			this.iter = (Iterable<Entry<K, V>>) iter;
		}

		@Override
		public Source<Entry<K, V>> newPond()
		{
			return new IteratorSource<Entry<K, V>>(iter.iterator());
		}
	}

	protected static class IterableSourcer<E> implements Sourcer<E>
	{
		protected final Iterable<E> iter;

		public IterableSourcer(Iterable<E> iter)
		{
			if (iter == null)
			{
				throw new NullPointerException();
			}
			this.iter = iter;
		}

		@Override
		public Source<E> newPond()
		{
			return new IteratorSource<E>(iter.iterator());
		}
	}

	protected static class IteratorSource<E> extends Source<E>
	{
		protected final Iterator<E> iter;

		public IteratorSource(Iterator<E> iter)
		{
			this.iter = iter;
		}

		@Override
		public void close() throws Exception
		{
			if (iter instanceof Closeable)
			{
				((Closeable) iter).close();
			}
		}

		@Override
		public boolean hasNext()
		{
			return iter.hasNext();
		}

		@Override
		public E next()
		{
			return iter.next();
		}
	}

	public static class JoinCanal<K, L, R> extends PairCanal<K, Tuple2<L, R>>
	{
		/**
		 * Map each joint in this Canal.
		 * 
		 * @param mapper
		 * @return
		 */
		public <W> Canal<W> mapJoint(final JointMapper<L, R, K, W> mapper)
		{
			return this.map(new Mapper<Tuple2<K, Tuple2<L, R>>, W>()
			{
				@Override
				public W map(Tuple2<K, Tuple2<L, R>> el)
				{
					return mapper.map(el._2._1, el._2._2, el._1);
				}
			});
		}
	}

	protected static abstract class Joiner<L, R, K, U, V, M, N> extends AbstractPond<L, Tuple2<K, Tuple2<M, N>>>
	{
		protected final Canal<R>		that;

		protected final Mapper<L, K>	kol;

		protected final Mapper<R, K>	kor;

		protected final Mapper<L, U>	vol;

		protected final Mapper<R, V>	vor;

		private Map<K, List<U>>			here;

		private Map<K, List<V>>			there;

		private Iterator<K>				iterK;

		private boolean					isEmptyK;

		private Iterator<U>				iterU;

		private Iterator<V>				iterV;

		private List<U>					listU;

		private List<V>					listV;

		private final List<U>			emptyU	= new ArrayList<U>();

		private final List<V>			emptyV	= new ArrayList<V>();

		private boolean					isEmptyU;

		private boolean					isEmptyV;

		private K						k;

		private M						m;

		private N						n;

		private final M					missM;

		private final N					missN;

		private byte					hasM;

		private byte					hasN;

		public Joiner(Canal<R> that, Mapper<L, K> kol, Mapper<R, K> kor, Mapper<L, U> vol, Mapper<R, V> vor)
		{
			this.that = that;
			this.kol = kol;
			this.kor = kor;
			this.vol = vol;
			this.vor = vor;
			this.missM = valLeft();
			this.missN = valRight();
		}

		@Override
		public void begin() throws Exception
		{
			this.here = group(this.upstream(), this.kol, this.vol);
			this.there = group(that.build(), this.kor, this.vor);
			this.iterK = keys(here.keySet(), there.keySet()).iterator();
			this.isEmptyK = !this.nextK();
		}

		@Override
		public boolean hasNext()
		{
			if (isEmptyK)
			{
				return false;
			}

			while (true)
			{
				if (iterV.hasNext())
				{
					n = valRight(iterV.next());
					hasN = 2;
				}
				else if (isEmptyV && needRight(isEmptyV))
				{
					n = missN;
					hasN = 1;
				}
				else
				{
					hasN = 0;
				}

				if (hasN < 2 || hasM < 2)
				{
					if (iterU.hasNext())
					{
						m = valLeft(iterU.next());
						hasM = 2;
						if (hasN == 0)
						{
							iterV = listV.iterator();
						}
					}
					else if (isEmptyU && needLeft(isEmptyU))
					{
						m = missM;
						hasM = 1;
					}
					else
					{
						hasM = 0;
					}
				}

				if (hasN <= 1 && hasM <= 1)
				{
					if (!iterK.hasNext())
					{
						return false;
					}
					this.nextK();
				}
				else if (hasN > 0 && hasM > 0)
				{
					break;
				}
			}

			return true;
		}

		protected abstract Set<K> keys(Set<K> left, Set<K> right);

		protected abstract boolean needLeft(boolean isEmpty);

		protected abstract boolean needRight(boolean isEmpty);

		@Override
		public Tuple2<K, Tuple2<M, N>> next()
		{
			return Tuple.of(k, Tuple.of(m, n));
		}

		private boolean nextK()
		{
			if (!iterK.hasNext())
			{
				return false;
			}

			k = iterK.next();
			listU = here.get(k);
			listV = there.get(k);
			listU = listU != null ? listU : emptyU;
			listV = listV != null ? listV : emptyV;
			isEmptyU = listU.isEmpty();
			isEmptyV = listV.isEmpty();
			iterU = listU.iterator();
			iterV = listV.iterator();
			hasM = 0;
			hasN = 0;

			return true;
		}

		protected abstract M valLeft();

		protected abstract M valLeft(U u);

		protected abstract N valRight();

		protected abstract N valRight(V v);
	}

	protected static abstract class JoinOp<L, R, K, U, V>
	{
		protected final Canal<R>		that;

		protected final Mapper<L, K>	kol;

		protected final Mapper<R, K>	kor;

		protected final Mapper<L, U>	vol;

		protected final Mapper<R, V>	vor;

		public JoinOp(Canal<R> that, Mapper<L, K> kol, Mapper<R, K> kor, Mapper<L, U> vol, Mapper<R, V> vor)
		{
			if (that == null)
			{
				throw new NullPointerException();
			}
			this.that = that;
			this.kol = kol;
			this.kor = kor;
			this.vol = vol;
			this.vor = vor;
		}
	}

	public static interface JointMapper<L, R, K, V>
	{
		public V map(L left, R right, K key);
	}

	protected static class LastOp<E> implements Evaluator<E, Option<E>>
	{
		protected final Filter<? super E> filter;

		public LastOp(Filter<? super E> filter)
		{
			if (filter == null)
			{
				throw new NullPointerException();
			}
			this.filter = filter;
		}

		@Override
		public Terminal<E, Option<E>> newPond()
		{
			return new AbstractTerminal<E, Option<E>>()
			{
				private boolean	found	= false;

				private E		result;

				@Override
				public void begin() throws Exception
				{
					try
					{
						E find = null;
						while (upstream().hasNext())
						{
							find = upstream().next();
							if (filter.filter(find))
							{
								result = find;
								found = true;
							}
						}
					}
					finally
					{
						try
						{
							this.end();
						}
						catch (Exception e)
						{
						}
					}
				}

				@Override
				public Option<E> get()
				{
					return found ? Canal.some(result) : Canal.<E> none();
				}
			};
		}
	}

	protected static class LeftJoiner<L, R, K, U, V> extends Joiner<L, R, K, U, V, U, Option<V>>
	{
		public LeftJoiner(Canal<R> that, Mapper<L, K> kol, Mapper<R, K> kor, Mapper<L, U> vol, Mapper<R, V> vor)
		{
			super(that, kol, kor, vol, vor);
		}

		@Override
		protected Set<K> keys(Set<K> left, Set<K> right)
		{
			return left;
		}

		@Override
		protected boolean needLeft(boolean isEmpty)
		{
			return !isEmpty;
		}

		@Override
		protected boolean needRight(boolean isEmpty)
		{
			return true;
		}

		@Override
		protected U valLeft()
		{
			return null;
		}

		@Override
		protected U valLeft(U u)
		{
			return u;
		}

		@Override
		protected Option<V> valRight()
		{
			return Option.none();
		}

		@Override
		protected Option<V> valRight(V v)
		{
			return Option.some(v);
		}
	}

	protected static class LeftJoinOp<L, R, K, U, V> extends JoinOp<L, R, K, U, V>
			implements Converter<L, Tuple2<K, Tuple2<U, Option<V>>>>
	{
		public LeftJoinOp(Canal<R> that, Mapper<L, K> kol, Mapper<R, K> kor, Mapper<L, U> vol, Mapper<R, V> vor)
		{
			super(that, kol, kor, vol, vor);
		}

		@Override
		public Pond<L, Tuple2<K, Tuple2<U, Option<V>>>> newPond()
		{
			return new LeftJoiner<L, R, K, U, V>(that, kol, kor, vol, vor);
		}
	}

	protected static class LimitOp<E> implements Converter<E, E>
	{
		protected final int limit;

		public LimitOp(int limit)
		{
			this.limit = limit;
		}

		@Override
		public Pond<E, E> newPond()
		{
			return new Wheel<E, E>()
			{
				@Override
				public boolean hasNext()
				{
					return (limit < 0 || index < limit) && upstream().hasNext();
				}

				@Override
				public E next()
				{
					index++;
					return upstream().next();
				}
			};
		}
	}

	protected static class MapOp<I, O> implements Converter<I, O>
	{
		protected final Mapper<? super I, ? extends O> mapper;

		public MapOp(Mapper<? super I, ? extends O> mapper)
		{
			if (mapper == null)
			{
				throw new NullPointerException();
			}
			this.mapper = mapper;
		}

		@Override
		public Pond<I, O> newPond()
		{
			return new Creek<I, O>()
			{
				@Override
				public O next()
				{
					try
					{
						return mapper.map(upstream().next());
					}
					catch (RuntimeException e)
					{
						throw e;
					}
					catch (Exception e)
					{
						throw new RuntimeException(e);
					}
				}
			};
		}
	}

	@SuppressWarnings("rawtypes")
	protected static class MappedComparator<O> implements Comparator<O>
	{
		protected final Mapper<O, Comparable> mapper;

		public MappedComparator(Mapper<O, Comparable> mapper)
		{
			this.mapper = mapper;
		}

		@SuppressWarnings("unchecked")
		@Override
		public int compare(O o1, O o2)
		{
			try
			{
				Comparable a = mapper.map(o1), b = mapper.map(o2);

				if (a == b)
				{
					return 0;
				}
				else if (a == null)
				{
					return -1;
				}
				else if (b == null)
				{
					return 1;
				}
				else
				{
					return a.compareTo(b);
				}
			}
			catch (RuntimeException e)
			{
				throw e;
			}
			catch (Exception e)
			{
				throw new RuntimeException(e);
			}
		}
	}

	protected static class MapWithStateOp<I, S, O> implements Converter<I, O>
	{
		protected final Producer<S>						stater;

		protected final StatefulMapper<? super I, S, O>	mapper;

		public MapWithStateOp(Producer<S> stater, StatefulMapper<? super I, S, O> mapper)
		{
			if (stater == null || mapper == null)
			{
				throw new NullPointerException();
			}
			this.stater = stater;
			this.mapper = mapper;
		}

		@Override
		public Pond<I, O> newPond()
		{
			return new Creek<I, O>()
			{
				private boolean	init	= false;

				private S		stat	= null;

				@Override
				public O next()
				{
					try
					{
						if (!init)
						{
							stat = stater.produce();
							init = true;
						}
						return mapper.map(upstream().next(), stat);
					}
					catch (RuntimeException e)
					{
						throw e;
					}
					catch (Exception e)
					{
						throw new RuntimeException(e);
					}
				}
			};
		}
	}

	protected static class MatchFindIterable implements Iterable<Matcher>
	{
		protected final Pattern			regex;

		protected final CharSequence	text;

		public MatchFindIterable(Pattern regex, CharSequence text)
		{
			if (regex == null || text == null)
			{
				throw new NullPointerException();
			}
			this.regex = regex;
			this.text = text;
		}

		@Override
		public Iterator<Matcher> iterator()
		{
			return new MatchFindIterator(regex, text);
		}
	}

	protected static class MatchFindIterator implements Iterator<Matcher>
	{
		protected final Matcher	m;

		private Boolean			find;

		public MatchFindIterator(Pattern regex, CharSequence text)
		{
			this.m = regex.matcher(text);
			this.find = m.find();
		}

		@Override
		public boolean hasNext()
		{
			if (find == null)
			{
				find = m.find();
			}
			return find;
		}

		@Override
		public Matcher next()
		{
			try
			{
				return m;
			}
			finally
			{
				find = null;
			}
		}

		@Override
		public void remove()
		{
			throw new UnsupportedOperationException();
		}
	}

	public static class NoMoreElement extends RuntimeException
	{
		/**
		 * 
		 */
		private static final long serialVersionUID = 1L;

		public NoMoreElement()
		{
			super();
		}
	}

	public static class None<E> extends Option<E>
	{
		public None()
		{
			this.setOperator(new EmptySourcer<E>());
		}

		@Override
		public E get() throws NoSuchElementException
		{
			throw new NoSuchElementException();
		}

		@Override
		public E get(Producer<Exception> raiser) throws Exception
		{
			if (raiser != null)
			{
				Exception ex = null;
				try
				{
					ex = raiser.produce();
				}
				catch (Exception e)
				{
					e.printStackTrace();
				}
				if (ex != null)
				{
					throw ex;
				}
			}
			return this.get();
		}

		@Override
		public boolean given()
		{
			return false;
		}

		@Override
		public E or(E defaultValue)
		{
			return defaultValue;
		}

		@Override
		public E or(Producer<? extends E> defaultProducer)
		{
			try
			{
				return defaultProducer.produce();
			}
			catch (RuntimeException e)
			{
				throw e;
			}
			catch (Exception e)
			{
				throw new RuntimeException(e);
			}
		}

		@SuppressWarnings("unchecked")
		@Override
		public Option<E> orElse(Option<? extends E> opt)
		{
			return (Option<E>) opt;
		}

		@SuppressWarnings("unchecked")
		@Override
		public Option<E> orElse(Producer<Option<? extends E>> opt)
		{
			try
			{
				return (Option<E>) opt.produce();
			}
			catch (RuntimeException e)
			{
				throw e;
			}
			catch (Exception e)
			{
				throw new RuntimeException(e);
			}
		}

		@Override
		public E orNull()
		{
			return null;
		}

		@Override
		public String toString()
		{
			return "None";
		}
	}

	protected static interface Operator<I, O>
	{
		Pond<I, O> newPond();
	}

	public static abstract class Option<E> extends Canal<E>
	{
		protected static final None<?> NONE = new None<Object>();

		@SuppressWarnings("unchecked")
		public static <T> None<T> none()
		{
			return (None<T>) NONE;
		}

		/**
		 * Please use {@link Option#Of(Object)} instead, in order to avoid
		 * ambiguous of {@code Canal.of(...)} methods.
		 */
		@Deprecated
		public static <T> Option<T> of(T value)
		{
			return Of(value);
		}

		/**
		 * Get Option object by value.
		 * 
		 * @param value
		 * @return {@code None} if {@code value == null} otherwise
		 *         {@code Some(value)} will be returned.
		 */
		@SuppressWarnings("unchecked")
		public static <T> Option<T> Of(T value)
		{
			return value != null ? new Some<T>(value) : (None<T>) NONE;
		}

		public static <T> T or(T value, Producer<? extends T> deft)
		{
			try
			{
				return value != null ? value : deft.produce();
			}
			catch (Exception e)
			{
				e.printStackTrace();
				return null;
			}
		}

		public static <T> T or(T value, T deft)
		{
			return value != null ? value : deft;
		}

		public static <T> Some<T> some(T value)
		{
			return new Some<T>(value);
		}

		@Override
		public Option<E> filter(Filter<? super E> filter)
		{
			try
			{
				if (this.given() && filter.filter(this.get()))
				{
					return this;
				}
				else
				{
					return none();
				}
			}
			catch (RuntimeException e)
			{
				throw e;
			}
			catch (Exception e)
			{
				throw new RuntimeException(e);
			}
		}

		public abstract E get();

		public abstract E get(Producer<Exception> raiser) throws Exception;

		public abstract boolean given();

		@Override
		public <F> Option<F> map(Mapper<? super E, ? extends F> mapper)
		{
			if (this.given())
			{
				try
				{
					return some((F) mapper.map(this.get()));
				}
				catch (RuntimeException e)
				{
					throw e;
				}
				catch (Exception e)
				{
					throw new RuntimeException(e);
				}
			}
			else
			{
				return none();
			}
		}

		public abstract E or(E defaultValue);

		public abstract E or(Producer<? extends E> defaultProducer);

		public abstract Option<E> orElse(Option<? extends E> opt);

		public abstract Option<E> orElse(Producer<Option<? extends E>> opt);

		public abstract E orNull();
	}

	public static class PairCanal<K, V> extends Canal<Tuple2<K, V>>
	{
		@Override
		public PairCanal<K, V> cache()
		{
			return super.cache().toPair();
		}

		/**
		 * Choose the tuples that should be passed to downstream.
		 * 
		 * @param chooser
		 * @return
		 */
		public PairCanal<K, V> choose(final StatefulMapper<? super K, ? super V, Boolean> chooser)
		{
			if (chooser == null)
			{
				throw new NullPointerException();
			}
			return this.filter(new Filter<Tuple2<K, V>>()
			{
				@Override
				public boolean filter(Tuple2<K, V> el) throws Exception
				{
					return chooser.map(el._1, el._2);
				}
			}).toPair();
		}

		public JSON collectAsJSON()
		{
			return collectAsJSON(null);
		}

		public JSON collectAsJSON(JSON json)
		{
			return (JSON) collectAsMap(json != null ? json : new JSON());
		}

		/**
		 * Collect elements into map.<br />
		 * It assumes that the upstream is a pair Canal.<br />
		 * In order to indicate the key/value type <br />
		 * please call like {@code Canal.<K,V>collectAsMap()}
		 * 
		 * @return
		 */
		public Map<K, V> collectAsMap()
		{
			return collectAsMap(null);
		}

		/**
		 * Count the number each key.<br />
		 * It assumes that the upstream is a pair Canal.
		 * 
		 * @return
		 */
		public Map<K, Integer> countByKey()
		{
			return countByKey(null);
		}

		@Override
		public PairCanal<K, V> distinct()
		{
			return super.distinct().toPair();
		}

		@Override
		public PairCanal<K, V> distinct(HashedEquality<? super Tuple2<K, V>> eql)
		{
			return super.distinct(eql).toPair();
		}

		@Override
		public PairCanal<K, V> distinct(Mapper<? super Tuple2<K, V>, ?> xtr)
		{
			return super.distinct(xtr).toPair();
		}

		@Override
		public PairCanal<K, V> filter(Filter<? super Tuple2<K, V>> pred)
		{
			return super.filter(pred).toPair();
		}

		/**
		 * Folder each value within same group.
		 * 
		 * @param initiator
		 * @param folder
		 * @return
		 */
		public <W> PairCanal<K, W> foldByKey(final Producer<W> initiator, final Reducer<V, W> folder)
		{
			if (initiator == null || folder == null)
			{
				throw new NullPointerException();
			}
			return this.groupByKey().mapValues(new Mapper<Canal<V>, W>()
			{
				@Override
				public W map(Canal<V> el) throws Exception
				{
					return el.fold(initiator.produce(), folder);
				}
			});
		}

		/**
		 * Full join with another Canal.
		 * 
		 * @param that
		 * @return
		 */
		public <W> JoinCanal<K, Option<V>, Option<W>> fullJoin(Canal<Tuple2<K, W>> that)
		{
			return fullJoin(that, new DefaultKop<Tuple2<K, V>, K>(), new DefaultKop<Tuple2<K, W>, K>())
					.<K, Tuple2<Option<V>, Option<W>>> toPair().toJoin();
		}

		/**
		 * Gather each value into correspondent group identified by same key.
		 * 
		 * @return
		 */
		public PairCanal<K, Canal<V>> groupByKey()
		{
			return this.groupBy(new DefaultKop<Tuple2<K, V>, K>(), new DefaultVop<Tuple2<K, V>, V>());
		}

		/**
		 * Filter pairs whose value statisfy the pred.
		 * 
		 * @param pred
		 * @return
		 */
		public PairCanal<K, V> having(final Filter<? super V> pred)
		{
			if (pred == null)
			{
				throw new NullPointerException();
			}
			return this.filter(new Filter<Tuple2<K, V>>()
			{
				@Override
				public boolean filter(Tuple2<K, V> el) throws Exception
				{
					return pred.filter(el._2);
				}
			}).toPair();
		}

		@Override
		public PairCanal<K, V> intersection(Canal<? extends Tuple2<K, V>> that)
		{
			return super.intersection(that).toPair();
		}

		@Override
		public PairCanal<K, V> intersection(Canal<? extends Tuple2<K, V>> that,
				HashedEquality<? super Tuple2<K, V>> cmp)
		{
			return super.intersection(that, cmp).toPair();
		}

		@Override
		public PairCanal<K, V> intersection(Canal<? extends Tuple2<K, V>> that, Mapper<? super Tuple2<K, V>, ?> xtr)
		{
			return super.intersection(that, xtr).toPair();
		}

		/**
		 * Inner join with another Canal.
		 * 
		 * @param that
		 * @return
		 */
		public <W> JoinCanal<K, V, W> join(Canal<Tuple2<K, W>> that)
		{
			return join(that, new DefaultKop<Tuple2<K, V>, K>(), new DefaultKop<Tuple2<K, W>, K>())
					.<K, Tuple2<V, W>> toPair().toJoin();
		}

		/**
		 * Pass each key of pair to downstream.
		 * 
		 * @return
		 */
		public Canal<K> keys()
		{
			return this.map(new DefaultKop<Tuple2<K, V>, K>());
		}

		/**
		 * Left join with another Canal.
		 * 
		 * @param that
		 * @return
		 */
		public <W> JoinCanal<K, V, Option<W>> leftJoin(Canal<Tuple2<K, W>> that)
		{
			return leftJoin(that, new DefaultKop<Tuple2<K, V>, K>(), new DefaultKop<Tuple2<K, W>, K>())
					.<K, Tuple2<V, Option<W>>> toPair().toJoin();
		}

		@Override
		public PairCanal<K, V> limit(int limit)
		{
			return super.limit(limit).toPair();
		}

		public <L> PairCanal<L, V> mapKey(final Mapper<? super K, ? extends L> mapper)
		{
			if (mapper == null)
			{
				throw new NullPointerException();
			}
			return this.map(new Mapper<Tuple2<K, V>, Tuple2<L, V>>()
			{
				@Override
				public Tuple2<L, V> map(Tuple2<K, V> el) throws Exception
				{
					return Tuple.of((L) mapper.map(el._1), el._2);
				}
			}).toPair();
		}

		/**
		 * Map each value in pair into a new value.
		 * 
		 * @param mapper
		 * @return
		 */
		public <W> PairCanal<K, W> mapValues(final Mapper<? super V, ? extends W> mapper)
		{
			if (mapper == null)
			{
				throw new NullPointerException();
			}
			return this.map(new Mapper<Tuple2<K, V>, Tuple2<K, W>>()
			{
				@Override
				public Tuple2<K, W> map(Tuple2<K, V> el) throws Exception
				{
					return Tuple.of(el._1, (W) mapper.map(el._2));
				}
			}).toPair();
		}

		/**
		 * Map each value in pair into a new value according to its key.
		 * 
		 * @param mapper
		 *            {@code (V,K) -> W}
		 * @return
		 */
		public <W> PairCanal<K, W> mapValues(final StatefulMapper<? super V, ? super K, ? extends W> mapper)
		{
			if (mapper == null)
			{
				throw new NullPointerException();
			}
			return this.map(new Mapper<Tuple2<K, V>, Tuple2<K, W>>()
			{
				@Override
				public Tuple2<K, W> map(Tuple2<K, V> el) throws Exception
				{
					return Tuple.of(el._1, (W) mapper.map(el._2, el._1));
				}
			}).toPair();
		}

		public <W> PairCanal<K, W> mapValuesCast(final Class<W> cls)
		{
			if (cls == null)
			{
				throw new NullPointerException();
			}
			return this.mapValues(new Mapper<V, W>()
			{
				@Override
				public W map(V el) throws Exception
				{
					return Tools.as(el, cls);
				}
			});
		}

		public <W> PairCanal<K, W> mapValuesCasted(Class<W> cls)
		{
			return this.mapValuesCast(cls).noNullValue();
		}

		public PairCanal<K, V> noNullKey()
		{
			return this.filter(new Filter<Tuple2<K, V>>()
			{
				@Override
				public boolean filter(Tuple2<K, V> el) throws Exception
				{
					return el._1 != null;
				}
			});
		}

		public PairCanal<K, V> noNullValue()
		{
			return this.filter(new Filter<Tuple2<K, V>>()
			{
				@Override
				public boolean filter(Tuple2<K, V> el) throws Exception
				{
					return el._2 != null;
				}
			});
		}

		@Override
		public PairCanal<K, V> peek(Action<? super Tuple2<K, V>> action)
		{
			return super.peek(action).toPair();
		}

		/**
		 * Reduce each value within same group.
		 * 
		 * @param reducer
		 * @return
		 */
		public PairCanal<K, V> reduceByKey(final Reducer<V, V> reducer)
		{
			if (reducer == null)
			{
				throw new NullPointerException();
			}
			return this.groupByKey().mapValues(new Mapper<Canal<V>, V>()
			{
				@Override
				public V map(Canal<V> el)
				{
					return el.reduce(reducer).get();
				}
			});
		}

		@Override
		public PairCanal<K, V> reverse()
		{
			return super.reverse().toPair();
		}

		/**
		 * Right join with another Canal.
		 * 
		 * @param that
		 * @return
		 */
		public <W> JoinCanal<K, Option<V>, W> rightJoin(Canal<Tuple2<K, W>> that)
		{
			return rightJoin(that, new DefaultKop<Tuple2<K, V>, K>(), new DefaultKop<Tuple2<K, W>, K>())
					.<K, Tuple2<Option<V>, W>> toPair().toJoin();
		}

		@Override
		public PairCanal<K, V> skip(int offset)
		{
			return super.skip(offset).toPair();
		}

		@Override
		@SuppressWarnings("rawtypes")
		public PairCanal<K, V> sortBy(Mapper<? super Tuple2<K, V>, Comparable> cmp)
		{
			return super.sortBy(cmp).toPair();
		}

		@Override
		@SuppressWarnings("rawtypes")
		public PairCanal<K, V> sortBy(Mapper<? super Tuple2<K, V>, Comparable>... cmps)
		{
			return super.sortBy(cmps).toPair();
		}

		@Override
		public PairCanal<K, V> sortBy(Object... orders)
		{
			return super.sortBy(orders).toPair();
		}

		@Override
		public PairCanal<K, V> sortWith()
		{
			return super.sortWith().toPair();
		}

		@Override
		public PairCanal<K, V> sortWith(boolean ascend)
		{
			return super.sortWith(ascend).toPair();
		}

		@Override
		public PairCanal<K, V> sortWith(Comparator<? super Tuple2<K, V>> cmp)
		{
			return super.sortWith(cmp).toPair();
		}

		@Override
		public PairCanal<K, V> sortWith(Comparator<? super Tuple2<K, V>> cmp, boolean ascend)
		{
			return super.sortWith(cmp, ascend).toPair();
		}

		@Override
		public PairCanal<K, V> subtract(Canal<? extends Tuple2<K, V>> that)
		{
			return super.subtract(that).toPair();
		}

		@Override
		public PairCanal<K, V> subtract(Canal<? extends Tuple2<K, V>> that, HashedEquality<? super Tuple2<K, V>> cmp)
		{
			return super.subtract(that, cmp).toPair();
		}

		@Override
		public PairCanal<K, V> subtract(Canal<? extends Tuple2<K, V>> that, Mapper<? super Tuple2<K, V>, ?> xtr)
		{
			return super.subtract(that, xtr).toPair();
		}

		@SuppressWarnings("unchecked")
		public <L, R> JoinCanal<K, L, R> toJoin()
		{
			return (JoinCanal<K, L, R>) new JoinCanal<K, L, R>().setUpstream(this).setOperator(
					new MapOp<Tuple2<K, V>, Tuple2<K, Tuple2<L, R>>>(new Mapper<Tuple2<K, V>, Tuple2<K, Tuple2<L, R>>>()
					{
						@Override
						public Tuple2<K, Tuple2<L, R>> map(Tuple2<K, V> el)
						{
							return (Tuple2<K, Tuple2<L, R>>) el;
						}
					}));
		}

		@Override
		public PairCanal<K, V> uncache()
		{
			return super.uncache().toPair();
		}

		@Override
		public PairCanal<K, V> union(Canal<? extends Tuple2<K, V>> that)
		{
			return super.union(that).toPair();
		}

		/**
		 * Pass each value of pair to downstream.
		 * 
		 * @return
		 */
		public Canal<V> values()
		{
			return this.map(new DefaultVop<Tuple2<K, V>, V>());
		}
	}

	protected static class PeekOp<E> implements Converter<E, E>
	{
		protected final Action<? super E> action;

		public PeekOp(Action<? super E> action)
		{
			if (action == null)
			{
				throw new NullPointerException();
			}
			this.action = action;
		}

		@Override
		public Pond<E, E> newPond()
		{
			return new Creek<E, E>()
			{
				@Override
				public E next()
				{
					E el = upstream().next();
					try
					{
						action.action(el);
					}
					catch (RuntimeException e)
					{
						throw e;
					}
					catch (Exception e)
					{
						throw new RuntimeException(e);
					}
					return el;
				}
			};
		}
	}

	public static interface PivotResultSetter<R>
	{
		public void set(R row, int rests, int inIdx, Object inItem, int aggIdx, Aggregator<?, ?>[] aggrs, Object value)
				throws Exception;
	}

	protected static interface Pond<I, O> extends CloseableIterator<O>
	{
		void begin() throws Exception;

		@Override
		void close() throws Exception;

		void end() throws Exception;

		boolean hasBegun();

		void setBegun();

		Pond<?, I> upstream();

		void upstream(Pond<?, I> up);
	}

	protected static class ProducedIterator<E> implements Iterator<E>
	{
		protected final Producer<E>	nexter;

		private boolean				has;

		private E					next;

		public ProducedIterator(Producer<E> nexter)
		{
			this.nexter = nexter;
			this.toNext();
		}

		@Override
		public boolean hasNext()
		{
			return has;
		}

		@Override
		public E next()
		{
			try
			{
				return next;
			}
			finally
			{
				this.toNext();
			}
		}

		@Override
		public void remove()
		{
			throw new UnsupportedOperationException();
		}

		protected void toNext()
		{
			try
			{
				this.next = this.nexter.produce();
				this.has = true;
			}
			catch (NoMoreElement e)
			{
				this.has = false;
				this.next = null;
			}
			catch (RuntimeException e)
			{
				throw e;
			}
			catch (Exception e)
			{
				throw new RuntimeException(e);
			}
		}
	}

	public static interface Producer<E>
	{
		E produce() throws Exception;
	}

	protected static class ReduceOp<E> implements Evaluator<E, Option<E>>
	{
		protected final Reducer<E, E>	reducer;

		protected final Filter<E>		until;

		public ReduceOp(Reducer<E, E> reducer, Filter<E> until)
		{
			if (reducer == null)
			{
				throw new NullPointerException();
			}
			this.reducer = reducer;
			this.until = until;
		}

		@Override
		public Terminal<E, Option<E>> newPond()
		{
			return new AbstractTerminal<E, Option<E>>()
			{
				private boolean	empty	= true;

				private E		result;

				@Override
				public void begin() throws Exception
				{
					try
					{
						E el = null;
						boolean meet = until == null;
						while (upstream().hasNext())
						{
							el = upstream().next();
							if (empty)
							{
								empty = false;
								result = el;
							}
							else
							{
								result = reducer.reduce(result, el);
							}
							if (until != null && until.filter(result))
							{
								meet = true;
								break;
							}
						}

						if (!meet)
						{
							empty = true;
						}
					}
					finally
					{
						try
						{
							this.end();
						}
						catch (Exception e)
						{
						}
					}
				}

				@Override
				public Option<E> get()
				{
					return empty ? Canal.<E> none() : Canal.some(result);
				}
			};
		}
	}

	protected static class ReverseComparable<D extends Comparable<D>> implements Comparable<D>
	{
		protected final D data;

		public ReverseComparable(D data)
		{
			this.data = data;
		}

		@Override
		public int compareTo(D o)
		{
			return ((ReverseComparable<D>) o).data.compareTo(this.data);
		}
	}

	protected static class ReverseOp<E> implements Converter<E, E>
	{
		@Override
		public Pond<E, E> newPond()
		{
			return new Heaper<E>()
			{
				@Override
				protected LinkedList<E> newSediment()
				{
					return new LinkedList<E>();
				}

				@Override
				protected void settle()
				{
					LinkedList<E> settle = (LinkedList<E>) this.sediment;

					while (upstream().hasNext())
					{
						settle.addFirst(upstream().next());
					}
				}
			};
		}
	}

	protected static class RightJoiner<L, R, K, U, V> extends Joiner<L, R, K, U, V, Option<U>, V>
	{
		public RightJoiner(Canal<R> that, Mapper<L, K> kol, Mapper<R, K> kor, Mapper<L, U> vol, Mapper<R, V> vor)
		{
			super(that, kol, kor, vol, vor);
		}

		@Override
		protected Set<K> keys(Set<K> left, Set<K> right)
		{
			return right;
		}

		@Override
		protected boolean needLeft(boolean isEmpty)
		{
			return true;
		}

		@Override
		protected boolean needRight(boolean isEmpty)
		{
			return !isEmpty;
		}

		@Override
		protected Option<U> valLeft()
		{
			return Option.none();
		}

		@Override
		protected Option<U> valLeft(U u)
		{
			return Option.some(u);
		}

		@Override
		protected V valRight()
		{
			return null;
		}

		@Override
		protected V valRight(V v)
		{
			return v;
		}
	}

	protected static class RightJoinOp<L, R, K, U, V> extends JoinOp<L, R, K, U, V>
			implements Converter<L, Tuple2<K, Tuple2<Option<U>, V>>>
	{
		public RightJoinOp(Canal<R> that, Mapper<L, K> kol, Mapper<R, K> kor, Mapper<L, U> vol, Mapper<R, V> vor)
		{
			super(that, kol, kor, vol, vor);
		}

		@Override
		public Pond<L, Tuple2<K, Tuple2<Option<U>, V>>> newPond()
		{
			return new RightJoiner<L, R, K, U, V>(that, kol, kor, vol, vor);
		}
	}

	public static class RowCanal<R extends Map<String, Object>> extends Canal<R>
	{
		public static <T extends Comparable<T>> Expr<Map<String, Object>, T> $(final String key)
		{
			return new Expr<Map<String, Object>, T>()
			{
				@SuppressWarnings("unchecked")
				@Override
				public T map(Map<String, Object> el) throws Exception
				{
					return (T) el.get(key);
				}
			}.as(key);
		}

		public static Expr<Map<String, Object>, ?>[] exprs(Expr<Map<String, Object>, ?>... exprs)
		{
			return exprs;
		}

		@Override
		public RowCanal<R> cache()
		{
			return super.cache().toRows();
		}

		@Override
		public RowCanal<R> distinct()
		{
			return this.distinct(eql());
		}

		@Override
		public RowCanal<R> distinct(HashedEquality<? super R> eql)
		{
			return super.distinct(eql).toRows();
		}

		@Override
		public RowCanal<R> distinct(Mapper<? super R, ?> xtr)
		{
			return super.distinct(xtr).toRows();
		}

		protected HashedEquality<R> eql()
		{
			return new HashedEquality<R>()
			{
				@Override
				public boolean equals(R a, R b)
				{
					return Tools.equals(a, b);
				}

				@Override
				public int hashCode(R obj)
				{
					if (obj == null)
					{
						return 0;
					}
					else
					{
						return Tools.hashCode(obj.values());
					}
				}
			};
		}

		@Override
		public RowCanal<R> filter(Filter<? super R> pred)
		{
			return super.filter(pred).toRows();
		}

		@Override
		public RowCanal<R> intersection(Canal<? extends R> that)
		{
			return this.intersection(that, eql());
		}

		@Override
		public RowCanal<R> intersection(Canal<? extends R> that, HashedEquality<? super R> cmp)
		{
			return super.intersection(that, cmp).toRows();
		}

		@Override
		public RowCanal<R> intersection(Canal<? extends R> that, Mapper<? super R, ?> xtr)
		{
			return super.intersection(that, xtr).toRows();
		}

		@Override
		public RowCanal<R> limit(int limit)
		{
			return super.limit(limit).toRows();
		}

		@Override
		public RowCanal<R> peek(Action<? super R> action)
		{
			return super.peek(action).toRows();
		}

		@SuppressWarnings("unchecked")
		public RowCanal<R> pivot(final Producer<R> rowIniter, Mapper<Object, String> prefixNamer,
				final Expr<? extends Map<String, Object>, ?>[] restKeys,
				Mapper<? extends Map<String, Object>, ?> forItem, Collection<Object> inList,
				final Aggregator<? extends Map<String, Object>, ?>... aggrs)
		{
			final Mapper<Object, String> prefixer = prefixNamer == null ? new Mapper<Object, String>()
			{
				@Override
				public String map(Object el) throws Exception
				{
					return String.valueOf(el);
				}
			} : prefixNamer;
			return super.pivot(new Mapper<Object[], R>()
			{
				@Override
				public R map(Object[] el) throws Exception
				{
					R r = rowIniter.produce();
					for (int i = 0; i < restKeys.length; i++)
					{
						r.put((String) restKeys[i].as(), el[i]);
					}
					return r;
				}
			}, new PivotResultSetter<R>()
			{
				@Override
				public void set(R row, int rests, int inIdx, Object inItem, int aggIdx, Aggregator<?, ?>[] aggrs,
						Object value) throws Exception
				{
					Object alias = aggrs[aggIdx].as();
					String label = prefixer.map(inItem) + (alias != null ? "_" + alias : "");
					row.put(label, value);
				}
			}, (Mapper<R, ?>[]) restKeys, (Mapper<R, ?>) forItem, inList, aggrs).toRows();
		}

		@Override
		public RowCanal<R> reverse()
		{
			return super.reverse().toRows();
		}

		@Override
		public RowCanal<R> skip(int offset)
		{
			return super.skip(offset).toRows();
		}

		@Override
		@SuppressWarnings("rawtypes")
		public RowCanal<R> sortBy(Mapper<? super R, Comparable> cmp)
		{
			return super.sortBy(cmp).toRows();
		}

		@Override
		@SuppressWarnings("rawtypes")
		public RowCanal<R> sortBy(Mapper<? super R, Comparable>... cmps)
		{
			return super.sortBy(cmps).toRows();
		}

		@Override
		public RowCanal<R> sortBy(Object... orders)
		{
			return super.sortBy(orders).toRows();
		}

		@Override
		public RowCanal<R> sortWith()
		{
			return super.sortWith().toRows();
		}

		@Override
		public RowCanal<R> sortWith(boolean ascend)
		{
			return super.sortWith(ascend).toRows();
		}

		@Override
		public RowCanal<R> sortWith(Comparator<? super R> cmp)
		{
			return super.sortWith(cmp).toRows();
		}

		@Override
		public RowCanal<R> sortWith(Comparator<? super R> cmp, boolean ascend)
		{
			return super.sortWith(cmp, ascend).toRows();
		}

		@Override
		public RowCanal<R> subtract(Canal<? extends R> that)
		{
			return this.subtract(that, eql());
		}

		@Override
		public RowCanal<R> subtract(Canal<? extends R> that, HashedEquality<? super R> cmp)
		{
			return super.subtract(that, cmp).toRows();
		}

		@Override
		public RowCanal<R> subtract(Canal<? extends R> that, Mapper<? super R, ?> xtr)
		{
			return super.subtract(that, xtr).toRows();
		}

		@Override
		public RowCanal<R> uncache()
		{
			return super.uncache().toRows();
		}

		@Override
		public RowCanal<R> union(Canal<? extends R> that)
		{
			return super.union(that).toRows();
		}

		public RowCanal<R> window(final Aggregator<? extends Map<String, Object>, ?>... aggrs)
		{
			return super.window(new StatefulMapper<R, Aggregator<R, ?>[], R>()
			{
				@Override
				public R map(R el, Aggregator<R, ?>[] st) throws Exception
				{
					return el;
				}
			}, new WindowFunctionResultSetter<R>()
			{
				@Override
				public void set(R row, int idx, Aggregator<R, ?> agg, Object res) throws Exception
				{
					row.put((String) agg.as(), res);
				}
			}, aggrs).toRows();
		}
	}

	public static class SelfMapper<E> implements Mapper<E, E>
	{
		@Override
		public E map(E el)
		{
			return el;
		}
	}

	protected static class SimpleWindowRanger<I> implements WindowRanger<I>
	{
		@Override
		public void range(int[] range, I[] rows, int from, int levelBegin, int levelEnd)
		{
			range[0] = 0;
			range[1] = levelEnd;
		}

		@Override
		public int step(I[] rows, int from, int levelBegin, int levelEnd) throws Exception
		{
			return levelEnd;
		}
	}

	public static class SingleUseIterable<E> implements Iterable<E>
	{
		protected final Iterator<E> iter;

		public SingleUseIterable(Iterator<E> iter)
		{
			if (iter == null)
			{
				throw new NullPointerException();
			}
			this.iter = iter;
		}

		public Canal<E> canal()
		{
			return Canal.of(this);
		}

		@Override
		public Iterator<E> iterator()
		{
			return iter;
		}
	}

	protected static class SkipOp<E> implements Converter<E, E>
	{
		protected final int offset;

		public SkipOp(int offset)
		{
			this.offset = offset;
		}

		@Override
		public Pond<E, E> newPond()
		{
			return new Wheel<E, E>()
			{
				@Override
				public void begin()
				{
					while (index++ < offset && upstream().hasNext())
					{
						upstream().next();
					}
				}

				@Override
				public E next()
				{
					return upstream().next();
				}
			};
		}
	}

	protected static class SlidingOp<E> implements Converter<E, Iterable<E>>
	{
		protected final int	size;

		protected final int	step;

		public SlidingOp(int size, int step)
		{
			this.size = size;
			this.step = step;
		}

		@Override
		public Pond<E, Iterable<E>> newPond()
		{
			return new Wheel<E, Iterable<E>>()
			{
				List<E>	window	= null;

				List<E>	next	= null;

				@Override
				public boolean hasNext()
				{
					if (size <= 0 || step <= 0)
					{
						return false;
					}

					if (next != null)
					{
						return true;
					}

					if (window == null)
					{
						window = step >= size ? new ArrayList<E>() : new LinkedList<E>();
					}
					else
					{
						int gap = step - size;
						while (gap > 0 && upstream().hasNext())
						{
							gap--;
							upstream().next();
						}
					}

					boolean add = false;
					while (window.size() < size && upstream().hasNext())
					{
						window.add(upstream().next());
						add = true;
					}

					if (!add)
					{
						return false;
					}

					next = new ArrayList<E>(window);

					if (step >= size)
					{
						window.clear();
					}
					else if (step <= size / 2)
					{
						LinkedList<E> list = (LinkedList<E>) window;
						for (int i = 0; i < step && !list.isEmpty(); i++)
						{
							list.removeFirst();
						}
					}
					else
					{
						LinkedList<E> last = (LinkedList<E>) window;
						window = new LinkedList<E>();
						LinkedList<E> list = (LinkedList<E>) window;
						int rest = size - step;
						for (int i = 0; i < rest && !last.isEmpty(); i++)
						{
							list.addFirst(last.removeLast());
						}
						last.clear();
					}

					return true;
				}

				@Override
				public Iterable<E> next()
				{
					try
					{
						return next;
					}
					finally
					{
						next = null;
					}
				}
			};
		}
	}

	protected static class SlidingRangeWindowRanger<I> implements WindowRanger<I>
	{
		protected static <I> int find(Mapper<I, ?> expr, I[] rows, int from, boolean toTail, boolean gt, boolean last,
				Number bound) throws Exception
		{
			int i = toTail ? from + 1 : from - 1;

			for (; toTail ? i < rows.length : i >= 0;)
			{
				if (gt)
				{
					if (last)
					{
						if (((Number) expr.map(rows[i])).doubleValue() > bound.doubleValue())
						{
							break;
						}
					}
					else
					{
						if (((Number) expr.map(rows[i])).doubleValue() >= bound.doubleValue())
						{
							break;
						}
					}
				}
				else
				{
					if (last)
					{
						if (((Number) expr.map(rows[i])).doubleValue() < bound.doubleValue())
						{
							break;
						}
					}
					else
					{
						if (((Number) expr.map(rows[i])).doubleValue() <= bound.doubleValue())
						{
							break;
						}
					}
				}

				if (toTail)
				{
					i++;
				}
				else
				{
					i--;
				}
			}

			return last ? (toTail ? i - 1 : i + 1) : i;
		}

		protected final Expr<? super I, ?>					expr;

		protected final Mapper<? super I, ? extends Number>	a;

		protected final Mapper<? super I, ? extends Number>	b;

		@SuppressWarnings("unchecked")
		public SlidingRangeWindowRanger(Expr<? super I, ?> expr, Mapper<? super I, ? extends Number>[] between)
		{
			this.expr = expr;
			this.a = (Mapper<? super I, ? extends Number>) (between[0] == null ? NULL : between[0]);
			this.b = (Mapper<? super I, ? extends Number>) (between[1] == null ? NULL : between[1]);
		}

		@Override
		public void range(int[] range, I[] rows, int from, int levelBegin, int levelEnd) throws Exception
		{
			Number aVal = a.map(rows[from]), bVal = b.map(rows[from]);

			if (aVal == null)
			{
				range[0] = 0;
			}
			else
			{
				double va = aVal.doubleValue();

				if (va == 0.0)
				{
					range[0] = levelBegin;
				}
				else
				{
					Double bound = ((Number) expr.map(rows[from])).doubleValue() + (expr.isAscend() ? 1 : -1) * va;
					if (expr.isAscend())
					{
						range[0] = find(expr, rows, va < 0 ? levelBegin : levelEnd - 1, va > 0, va > 0, va < 0, bound);
					}
					else
					{
						range[0] = find(expr, rows, va < 0 ? levelBegin : levelEnd - 1, va > 0, va < 0, va < 0, bound);
					}
				}
			}

			if (bVal == null)
			{
				range[1] = rows.length;
			}
			else
			{
				double vb = bVal.doubleValue();

				if (vb == 0.0)
				{
					range[1] = levelEnd;
				}
				else
				{
					Double bound = ((Number) expr.map(rows[from])).doubleValue() + (expr.isAscend() ? 1 : -1) * vb;
					if (expr.isAscend())
					{
						range[1] = find(expr, rows, vb > 0 ? levelEnd - 1 : levelBegin, vb > 0, vb > 0, vb > 0, bound)
								+ 1;
					}
					else
					{
						range[1] = find(expr, rows, vb > 0 ? levelEnd - 1 : levelBegin, vb > 0, vb < 0, vb > 0, bound)
								+ 1;
					}
				}
			}
		}

		@Override
		public int step(I[] rows, int from, int levelBegin, int levelEnd) throws Exception
		{
			return levelEnd;
		}
	}

	protected static class SlidingRowsWindowRanger<I> implements WindowRanger<I>
	{
		protected final Mapper<? super I, ? extends Number>	a;

		protected final Mapper<? super I, ? extends Number>	b;

		@SuppressWarnings("unchecked")
		public SlidingRowsWindowRanger(Mapper<? super I, ? extends Number>[] between)
		{
			this.a = (Mapper<? super I, ? extends Number>) (between[0] == null ? NULL : between[0]);
			this.b = (Mapper<? super I, ? extends Number>) (between[1] == null ? NULL : between[1]);
		}

		@Override
		public void range(int[] range, I[] rows, int from, int levelBegin, int levelEnd) throws Exception
		{
			Number aVal = a.map(rows[from]), bVal = b.map(rows[from]);

			if (aVal == null)
			{
				range[0] = 0;
			}
			else if (aVal.intValue() == 0)
			{
				range[0] = from;
			}
			else
			{
				range[0] = Math.min(Math.max(from + aVal.intValue(), 0), rows.length);
			}

			if (bVal == null)
			{
				range[1] = rows.length;
			}
			else if (bVal.intValue() == 0)
			{
				range[1] = from + 1;
			}
			else
			{
				range[1] = Math.min(Math.max(from + bVal.intValue() + 1, 0), rows.length);
			}
		}

		@Override
		public int step(I[] rows, int from, int levelBegin, int levelEnd) throws Exception
		{
			return from + 1;
		}
	}

	public static class Some<E> extends Option<E>
	{
		protected static class SomeSourcer<T> implements Sourcer<T>
		{
			protected class SomeSource extends Source<T>
			{
				protected boolean first = true;

				@Override
				public boolean hasNext()
				{
					return first;
				}

				@Override
				public T next()
				{
					try
					{
						return SomeSourcer.this.value;
					}
					finally
					{
						first = false;
					}
				}
			}

			protected final T value;

			protected SomeSourcer(T value)
			{
				this.value = value;
			}

			@Override
			public Source<T> newPond()
			{
				return new SomeSource();
			}
		}

		protected final E value;

		public Some(E val)
		{
			this.value = val;
			this.setOperator(new SomeSourcer<E>(val));
		}

		@Override
		public E get()
		{
			return value;
		}

		@Override
		public E get(Producer<Exception> raiser)
		{
			return value;
		}

		@Override
		public boolean given()
		{
			return true;
		}

		@Override
		public E or(E defaultValue)
		{
			return value;
		}

		@Override
		public E or(Producer<? extends E> defaultProducer)
		{
			return value;
		}

		@Override
		public Option<E> orElse(Option<? extends E> opt)
		{
			return this;
		}

		@Override
		public Option<E> orElse(Producer<Option<? extends E>> opt)
		{
			return this;
		}

		@Override
		public E orNull()
		{
			return value;
		}

		@Override
		public String toString()
		{
			return "Some(" + value + ")";
		}
	}

	protected static class SortByOp<E> implements Converter<E, E>
	{
		protected final Comparator<? super E> cmps;

		public SortByOp(List<Comparator<? super E>> cmps)
		{
			this.cmps = comparator(cmps);
		}

		@Override
		public Pond<E, E> newPond()
		{
			return new Heaper<E>()
			{
				@Override
				protected Collection<E> newSediment()
				{
					return new ArrayList<E>();
				}

				@Override
				protected void settle()
				{
					while (upstream().hasNext())
					{
						this.sediment.add(upstream().next());
					}
					Collections.sort((List<E>) this.sediment, cmps);
				}
			};
		}
	}

	protected static class SortWithOp<E> implements Converter<E, E>
	{
		protected final Comparator<? super E> cmp;

		@SuppressWarnings("unchecked")
		public SortWithOp(final Comparator<? super E> cmp, boolean ascend)
		{
			this.cmp = (Comparator<? super E>) (ascend ? cmp : inverse(cmp));
		}

		@Override
		public Pond<E, E> newPond()
		{
			return new Heaper<E>()
			{
				@Override
				protected Collection<E> newSediment()
				{
					return new ArrayList<E>();
				}

				@Override
				protected void settle()
				{
					while (upstream().hasNext())
					{
						this.sediment.add(upstream().next());
					}
					Collections.sort((List<E>) this.sediment, cmp);
				}
			};
		}
	}

	protected static abstract class Source<E> implements Pond<E, E>
	{
		private boolean begun = false;

		@Override
		public void begin() throws Exception
		{
		}

		@Override
		public void close() throws Exception
		{
		}

		@Override
		public void end() throws Exception
		{
			this.close();
		}

		@Override
		public boolean hasBegun()
		{
			return begun;
		}

		@Override
		public void remove()
		{
			throw new UnsupportedOperationException();
		}

		@Override
		public void setBegun()
		{
			this.begun = true;
		}

		@Override
		public Pond<?, E> upstream()
		{
			return null;
		}

		@Override
		public void upstream(Pond<?, E> up)
		{
		}
	}

	protected static interface Sourcer<E> extends Operator<E, E>
	{
		Source<E> newPond();
	}

	protected static class StratifyPond<E> extends AbstractPond<E, Canal<E>>
	{
		protected final Comparator<? super E>	cmp;

		private Iterator<Iterable<E>>			res;

		public StratifyPond(Comparator<? super E> cmp)
		{
			this.cmp = cmp;
		}

		@Override
		public void begin()
		{
			List<E> dat = new ArrayList<E>();

			while (this.upstream().hasNext())
			{
				dat.add(this.upstream().next());
			}

			this.res = stratify(dat, cmp).iterator();
		}

		@Override
		public boolean hasNext()
		{
			return res.hasNext();
		}

		@Override
		public Canal<E> next()
		{
			return Canal.of(res.next());
		}
	}

	protected static class StratifyWithOp<E> implements Converter<E, Canal<E>>
	{
		protected final Comparator<? super E> cmp;

		public StratifyWithOp(Comparator<? super E> cmp)
		{
			this.cmp = cmp;
		}

		@Override
		public Pond<E, Canal<E>> newPond()
		{
			return new StratifyPond<E>(cmp);
		}
	}

	protected static class StringConcater<E> implements Evaluator<E, String>
	{
		protected final CharSequence	split;

		protected final CharSequence	prefix;

		protected final CharSequence	suffix;

		protected final boolean			emptyWrap;

		public StringConcater(CharSequence split, CharSequence prefix, CharSequence suffix, boolean emptyWrap)
		{
			this.split = split == null || split.length() == 0 ? null : split;
			this.prefix = prefix == null || prefix.length() == 0 ? null : prefix;
			this.suffix = suffix == null || suffix.length() == 0 ? null : suffix;
			this.emptyWrap = emptyWrap;
		}

		@Override
		public Terminal<E, String> newPond()
		{
			return new AbstractTerminal<E, String>()
			{
				private StringBuilder	buff	= new StringBuilder();

				private boolean			empty	= true;

				@Override
				public void begin()
				{
					try
					{
						while (upstream().hasNext())
						{
							if (empty)
							{
								empty = false;
							}
							else if (split != null)
							{
								buff.append(split);
							}
							buff.append(upstream().next());
						}

						if (emptyWrap || !empty)
						{
							if (prefix != null)
							{
								buff.insert(0, prefix);
							}
							if (suffix != null)
							{
								buff.append(suffix);
							}
						}
					}
					finally
					{
						try
						{
							this.end();
						}
						catch (Exception e)
						{
						}
					}
				}

				@Override
				public String get()
				{
					return buff.toString();
				}
			};
		}
	}

	protected static class SubtractOp<E> implements Converter<E, E>
	{
		protected final Canal<E>					that;

		protected final HashedEquality<? super E>	eql;

		@SuppressWarnings("unchecked")
		public SubtractOp(Canal<? extends E> that, HashedEquality<? super E> eql)
		{
			if (that == null)
			{
				throw new NullPointerException();
			}
			this.that = (Canal<E>) that;
			this.eql = eql;
		}

		@Override
		public Pond<E, E> newPond()
		{
			return new SubtractPond<E>(that, eql);
		}
	}

	protected static class SubtractPond<E> extends Dam<E, E, E>
	{
		protected final HashedEquality<? super E>	eql;

		private Set<E>								there;

		private E									here;

		public SubtractPond(Canal<E> that, HashedEquality<? super E> eql)
		{
			super(that);
			this.eql = eql;
		}

		@Override
		public void begin()
		{
			there = (Set<E>) that.collect(eql == null ? new HashSet<E>() : new WrappedHashSet<E>(eql));
		}

		@Override
		public boolean hasNext()
		{
			while (upstream().hasNext())
			{
				here = upstream().next();
				if (!there.contains(here))
				{
					return true;
				}
			}
			return false;
		}

		@Override
		public E next()
		{
			return here;
		}
	}

	public static class Success<E> implements Try<E>
	{
		public final E value;

		public Success(E value)
		{
			this.value = value;
		}

		@Override
		public Try<E> filter(Filter<? super E> pred)
		{
			try
			{
				if (!pred.filter(value))
				{
					return new Failure<E>(new NoSuchElementException());
				}
			}
			catch (Throwable e)
			{
				return new Failure<E>(e);
			}

			return this;
		}

		@Override
		public <D> Try<D> flatMap(Mapper<? super E, ? extends Try<D>> mapper)
		{
			try
			{
				return mapper.map(value);
			}
			catch (Throwable err)
			{
				return new Failure<D>(err);
			}
		}

		@Override
		public <D> D fold(Mapper<Throwable, ? extends D> mapFail, Mapper<? super E, ? extends D> mapSucc)
		{
			try
			{
				return mapSucc.map(value);
			}
			catch (RuntimeException e)
			{
				throw e;
			}
			catch (Exception e)
			{
				throw new RuntimeException(e);
			}
		}

		@Override
		public void foreach(Action<? super E> action)
		{
			try
			{
				action.action(value);
			}
			catch (RuntimeException e)
			{
				throw e;
			}
			catch (Exception e)
			{
				throw new RuntimeException(e);
			}
		}

		@Override
		public E get()
		{
			return value;
		}

		@Override
		public E get(Producer<Exception> raiser)
		{
			return value;
		}

		@Override
		public boolean isFailure()
		{
			return false;
		}

		@Override
		public boolean isSuccess()
		{
			return true;
		}

		@Override
		public <D> Try<D> map(Mapper<? super E, ? extends D> mapper)
		{
			try
			{
				return new Success<D>(mapper.map(value));
			}
			catch (Throwable err)
			{
				return new Failure<D>(err);
			}
		}

		@Override
		public E or(E deft)
		{
			return value;
		}

		@Override
		public E or(Producer<? extends E> deft)
		{
			return value;
		}

		@Override
		public Try<E> orElse(Producer<? extends Try<E>> deft)
		{
			return this;
		}

		@Override
		public Try<E> orElse(Try<E> deft)
		{
			return this;
		}

		@Override
		public Try<E> recover(Mapper<Throwable, ? extends E> recover)
		{
			return this;
		}

		@Override
		public Try<E> recoverWith(Mapper<Throwable, ? extends Try<E>> recover)
		{
			return this;
		}

		@Override
		public Option<E> toOption()
		{
			return Option.some(value);
		}

		@Override
		public <D> Try<D> transform(Mapper<? super E, ? extends Try<D>> mapSucc,
				Mapper<Throwable, ? extends Try<D>> mapFail)
		{
			try
			{
				return mapSucc.map(value);
			}
			catch (RuntimeException e)
			{
				throw e;
			}
			catch (Exception e)
			{
				throw new RuntimeException(e);
			}
		}
	}

	protected static class TakeOp<E> implements Evaluator<E, Collection<E>>
	{
		protected final int				limit;

		protected final Collection<E>	result;

		public TakeOp(int limit, Collection<E> result)
		{
			this.limit = limit;
			this.result = result;
		}

		@Override
		public Terminal<E, Collection<E>> newPond()
		{
			return new Desilter<E>()
			{
				@Override
				protected Collection<E> newSediment()
				{
					return result == null ? super.newSediment() : result;
				}

				@Override
				protected void settle()
				{
					int i = 0;
					while (i < limit && upstream().hasNext())
					{
						sediment.add(upstream().next());
						i++;
					}
				}
			};
		}
	}

	protected static interface Terminal<E, T> extends Pond<E, E>
	{
		T get();
	}

	public static interface Try<E>
	{
		public Try<E> filter(Filter<? super E> pred);

		public <D> Try<D> flatMap(Mapper<? super E, ? extends Try<D>> mapper);

		public <D> D fold(Mapper<Throwable, ? extends D> mapFail, Mapper<? super E, ? extends D> mapSucc);

		public void foreach(Action<? super E> action);

		public E get() throws Exception;

		public E get(Producer<Exception> raiser) throws Exception;

		public boolean isFailure();

		public boolean isSuccess();

		public <D> Try<D> map(Mapper<? super E, ? extends D> mapper);

		public E or(E deft);

		public E or(Producer<? extends E> deft);

		public Try<E> orElse(Producer<? extends Try<E>> deft);

		public Try<E> orElse(Try<E> deft);

		public Try<E> recover(Mapper<Throwable, ? extends E> recover);

		public Try<E> recoverWith(Mapper<Throwable, ? extends Try<E>> recover);

		public Option<E> toOption();

		public <D> Try<D> transform(Mapper<? super E, ? extends Try<D>> mapSucc,
				Mapper<Throwable, ? extends Try<D>> mapFail);
	}

	public static abstract class Tuple implements Serializable, Iterable<Object>, Comparable<Tuple>
	{
		public static class TupleIndexOutOfBoundsException extends IndexOutOfBoundsException
		{
			/**
			 * 
			 */
			private static final long serialVersionUID = 1L;

			public TupleIndexOutOfBoundsException()
			{
				super();
			}

			public TupleIndexOutOfBoundsException(int index)
			{
				super("Tuple index out of range: " + index);
			}

			public TupleIndexOutOfBoundsException(String msg)
			{
				super(msg);
			}
		}

		protected class TupleIterator implements Iterator<Object>
		{
			private int index = 1;

			@Override
			public boolean hasNext()
			{
				return index <= size();
			}

			@Override
			public Object next()
			{
				return get(index++);
			}

			@Override
			public void remove()
			{
				throw new UnsupportedOperationException();
			}
		}

		/**
		 * 
		 */
		private static final long serialVersionUID = 1L;

		@SuppressWarnings("unchecked")
		protected static <E> int compare(Comparable<E> a, Comparable<E> b)
		{
			if (a == b)
			{
				return 0;
			}
			else if (a != null && b != null)
			{
				return a.compareTo((E) b);
			}
			else if (a == null)
			{
				return -1;
			}
			else
			{
				return 1;
			}
		}

		public static int compare(Tuple t1, Tuple t2)
		{
			if (t1 == t2)
			{
				return 0;
			}
			else
			{
				return t1.size() != t2.size() ? t1.size() - t2.size() : t1.compare(t2);
			}
		}

		public static <E1> Tuple1<E1> of(E1 _1)
		{
			return new Tuple1<E1>(_1);
		}

		public static <E1, E2> Tuple2<E1, E2> of(E1 _1, E2 _2)
		{
			return new Tuple2<E1, E2>(_1, _2);
		}

		public static <E1, E2, E3> Tuple3<E1, E2, E3> of(E1 _1, E2 _2, E3 _3)
		{
			return new Tuple3<E1, E2, E3>(_1, _2, _3);
		}

		/**
		 * Compare with another tuple which has the same length.
		 * 
		 * @param t
		 *            Another tuple which has the same length.
		 * @return
		 */
		protected abstract int compare(Tuple t);

		@Override
		public int compareTo(Tuple t)
		{
			return compare(this, t);
		}

		protected void ensureIndex(int index)
		{
			if (index <= 0 || index > size())
			{
				throw new TupleIndexOutOfBoundsException(index);
			}
		}

		/**
		 * Compare with another tuple which is the same class.
		 * 
		 * @param t
		 *            Another tuple which is the same class
		 * @return
		 */
		protected abstract boolean equal(Tuple t);

		@Override
		public boolean equals(Object o)
		{
			if (o == null || !this.getClass().equals(o.getClass()))
			{
				return false;
			}
			else if (this == o)
			{
				return true;
			}
			else
			{
				return this.equal((Tuple) o);
			}
		}

		protected Field field(int i)
		{
			try
			{
				return this.getClass().getDeclaredField("_" + i);
			}
			catch (Exception e)
			{
				return null;
			}
		}

		protected Object get(int i)
		{
			ensureIndex(i);
			try
			{
				return field(i).get(this);
			}
			catch (Exception e)
			{
				return null;
			}
		}

		@Override
		public abstract int hashCode();

		@Override
		public Iterator<Object> iterator()
		{
			return new TupleIterator();
		}

		public abstract <T extends Tuple> T reverse();

		public abstract int size();

		@Override
		public abstract String toString();
	}

	public static class Tuple1<E1> extends Tuple
	{
		/**
		 * 
		 */
		private static final long	serialVersionUID	= 1L;

		public final E1				_1;

		public Tuple1(E1 _1)
		{
			this._1 = _1;
		}

		@SuppressWarnings({ "unchecked", "rawtypes" })
		@Override
		protected int compare(Tuple t)
		{
			Tuple1<E1> that = (Tuple1<E1>) t;
			int c = 0;
			if ((c = compare((Comparable) this._1, (Comparable) that._1)) != 0)
			{
				return c;
			}
			else
			{
				return 0;
			}
		}

		@Override
		protected boolean equal(Tuple t)
		{
			Tuple1<?> that = (Tuple1<?>) t;
			return Tools.equals(this._1, that._1);
		}

		@Override
		public int hashCode()
		{
			int h = 1;
			h = 31 * h + (this._1 != null ? this._1.hashCode() : 0);
			return h;
		}

		@SuppressWarnings("unchecked")
		@Override
		public <T extends Tuple> T reverse()
		{
			return (T) this;
		}

		@Override
		public int size()
		{
			return 1;
		}

		@Override
		public String toString()
		{
			return "(" + this._1 + ")";
		}
	}

	public static class Tuple2<E1, E2> extends Tuple
	{
		/**
		 * 
		 */
		private static final long	serialVersionUID	= 1L;

		public final E1				_1;

		public final E2				_2;

		public Tuple2(E1 _1, E2 _2)
		{
			this._1 = _1;
			this._2 = _2;
		}

		@SuppressWarnings({ "unchecked", "rawtypes" })
		@Override
		protected int compare(Tuple t)
		{
			Tuple2<E1, E2> that = (Tuple2<E1, E2>) t;
			int c = 0;
			if ((c = compare((Comparable) this._1, (Comparable) that._1)) != 0)
			{
				return c;
			}
			else if ((c = compare((Comparable) this._2, (Comparable) that._2)) != 0)
			{
				return c;
			}
			else
			{
				return 0;
			}
		}

		@Override
		protected boolean equal(Tuple t)
		{
			Tuple2<?, ?> that = (Tuple2<?, ?>) t;
			return Tools.equals(this._1, that._1) //
					&& Tools.equals(this._2, that._2);
		}

		@Override
		public int hashCode()
		{
			int h = 1;
			h = 31 * h + (this._1 != null ? this._1.hashCode() : 0);
			h = 31 * h + (this._2 != null ? this._2.hashCode() : 0);
			return h;
		}

		@SuppressWarnings("unchecked")
		@Override
		public Tuple2<E2, E1> reverse()
		{
			return Tuple.of(_2, _1);
		}

		@Override
		public int size()
		{
			return 2;
		}

		@Override
		public String toString()
		{
			return "(" + this._1 + ", " + this._2 + ")";
		}
	}

	public static class Tuple3<E1, E2, E3> extends Tuple
	{
		/**
		 * 
		 */
		private static final long	serialVersionUID	= 1L;

		public final E1				_1;

		public final E2				_2;

		public final E3				_3;

		public Tuple3(E1 _1, E2 _2, E3 _3)
		{
			this._1 = _1;
			this._2 = _2;
			this._3 = _3;
		}

		@SuppressWarnings({ "unchecked", "rawtypes" })
		@Override
		protected int compare(Tuple t)
		{
			Tuple3<E1, E2, E3> that = (Tuple3<E1, E2, E3>) t;
			int c = 0;
			if ((c = compare((Comparable) this._1, (Comparable) that._1)) != 0)
			{
				return c;
			}
			else if ((c = compare((Comparable) this._2, (Comparable) that._2)) != 0)
			{
				return c;
			}
			else if ((c = compare((Comparable) this._3, (Comparable) that._3)) != 0)
			{
				return c;
			}
			else
			{
				return 0;
			}
		}

		@Override
		protected boolean equal(Tuple t)
		{
			Tuple3<?, ?, ?> that = (Tuple3<?, ?, ?>) t;
			return Tools.equals(this._1, that._1) //
					&& Tools.equals(this._2, that._2) //
					&& Tools.equals(this._3, that._3);
		}

		@Override
		public int hashCode()
		{
			int h = 1;
			h = 31 * h + (this._1 != null ? this._1.hashCode() : 0);
			h = 31 * h + (this._2 != null ? this._2.hashCode() : 0);
			h = 31 * h + (this._3 != null ? this._3.hashCode() : 0);
			return h;
		}

		@SuppressWarnings("unchecked")
		@Override
		public Tuple3<E3, E2, E1> reverse()
		{
			return Tuple.of(_3, _2, _1);
		}

		@Override
		public int size()
		{
			return 3;
		}

		@Override
		public String toString()
		{
			return "(" + this._1 + ", " + this._2 + ", " + this._3 + ")";
		}
	}

	protected static class UnionOp<E> implements Converter<E, E>
	{
		protected final Canal<E>	self;

		protected final Canal<E>	that;

		@SuppressWarnings("unchecked")
		public UnionOp(Canal<E> self, Canal<? extends E> that)
		{
			if (self == null || that == null)
			{
				throw new NullPointerException();
			}
			this.self = self;
			this.that = (Canal<E>) that;
		}

		@Override
		public Pond<E, E> newPond()
		{
			return new UnionPond<E>(self.build(), that.build());
		}
	}

	protected static class UnionPond<E> extends AbstractPond<E, E>
	{
		protected final Pond<?, E>	self;

		protected final Pond<?, E>	that;

		private boolean				here	= true;

		public UnionPond(Pond<?, E> self, Pond<?, E> that)
		{
			this.self = self;
			this.that = that;
		}

		@Override
		public void begin()
		{
		}

		@Override
		public boolean hasNext()
		{
			if (self.hasNext())
			{
				return true;
			}
			else if (that.hasNext())
			{
				here = false;
				return true;
			}
			else
			{
				return false;
			}
		}

		@Override
		public E next()
		{
			if (here)
			{
				return self.next();
			}
			else
			{
				return that.next();
			}
		}
	}

	protected static class UntilOp<E> implements Converter<E, E>
	{
		protected final Filter<E>	until;

		protected final Option<E>[]	drop;

		public UntilOp(Filter<E> until, Option<E>[] drop)
		{
			if (until == null)
			{
				throw new NullPointerException();
			}
			this.until = until;
			this.drop = drop;
		}

		@Override
		public Pond<E, E> newPond()
		{
			return new Wheel<E, E>()
			{
				boolean	over	= false;
				boolean	take	= true;
				E		next	= null;

				@Override
				public void begin()
				{
					if (drop != null && drop.length > 0)
					{
						drop[0] = Option.none();
					}
					super.begin();
				}

				@Override
				public boolean hasNext()
				{
					if (over)
					{
						return false;
					}
					else if (!take)
					{
						return true;
					}
					else if (!upstream().hasNext())
					{
						return false;
					}
					else
					{
						next = upstream().next();
						try
						{
							if (until.filter(next))
							{
								if (drop != null && drop.length > 0)
								{
									drop[0] = Option.some(next);
								}
								over = true;
								next = null;
								take = true;
								return false;
							}
							else
							{
								take = false;
								return true;
							}
						}
						catch (RuntimeException e)
						{
							throw e;
						}
						catch (Exception e)
						{
							throw new RuntimeException(e);
						}
					}
				}

				@Override
				public E next()
				{
					try
					{
						return next;
					}
					finally
					{
						take = true;
					}
				}
			};
		}
	}

	protected static abstract class Wheel<I, O> extends AbstractPond<I, O>
	{
		/**
		 * The index of current iterating element.<br />
		 * This index should {@code +1} just after {@code upstream().next()} is
		 * called and before any other action.
		 */
		protected long index = 0;

		@Override
		public void begin()
		{
		}

		@Override
		public boolean hasNext()
		{
			return upstream().hasNext();
		}
	}

	public static interface Window<R>
	{
		public Mapper<? super R, ? extends Number>[] between();

		public boolean isByRows();

		public Expr<? super R, ?>[] orderBy();

		public Expr<? super R, ?>[] partBy();
	}

	public static interface WindowFunctionResultSetter<R>
	{
		public void set(R row, int idx, Aggregator<R, ?> agg, Object res) throws Exception;
	}

	public static class WindowFunctions<I>
	{
		protected static class COUNT<I> extends AbstractAggregator<I, Integer>
		{
			protected final boolean			distinct;

			protected final Mapper<I, ?>	vop;

			public COUNT(boolean distinct, Mapper<I, ?> vop)
			{
				if (vop == null)
				{
					throw new NullPointerException();
				}
				this.distinct = distinct;
				this.vop = vop;
			}

			@Override
			public Integer update(Object gather, I[] rows, int winFrom, int winTo) throws Exception
			{
				if (distinct)
				{
					Set<Object> set = new HashSet<Object>();
					Object val = null;
					for (int i = winFrom; i < winTo; i++)
					{
						if ((val = vop.map(rows[i])) != null)
						{
							set.add(val);
						}
					}
					return set.size();
				}
				else
				{
					int count = 0;
					for (int i = winFrom; i < winTo; i++)
					{
						if (vop.map(rows[i]) != null)
						{
							count++;
						}
					}
					return count;
				}
			}
		}

		protected static class DENSE_RANK<I> extends AbstractAggregator<I, Integer>
		{
			@Override
			public Mapper<I, Number>[] between()
			{
				return null;
			}

			@Override
			public Object gather(Object acc, I[] rows, int levelFrom, int levelTo) throws Exception
			{
				return ((Integer) acc) + 1;
			}

			@Override
			public Integer initial()
			{
				return 0;
			}
		}

		protected static class FIRST_VALUE<I, O> extends AbstractAggregator<I, O>
		{
			protected final Mapper<I, ? extends O>	vop;

			protected final boolean					ignoreNulls;

			public FIRST_VALUE(Mapper<I, ? extends O> vop, boolean ignoreNulls)
			{
				if (vop == null)
				{
					throw new NullPointerException();
				}
				this.vop = vop;
				this.ignoreNulls = ignoreNulls;
			}

			@Override
			public O update(Object gather, I[] rows, int winFrom, int winTo) throws Exception
			{
				O d = null;
				for (int i = winFrom; i < winTo; i++)
				{
					if ((d = vop.map(rows[i])) != null || !ignoreNulls)
					{
						return d;
					}
				}
				return null;
			}
		}

		public abstract class Item<O extends Comparable<O>> extends Expr<I, O>
		{
			@Override
			public Item<O> asc()
			{
				super.asc();
				return this;
			}

			@Override
			public Item<O> desc()
			{
				super.desc();
				return this;
			}

			@Override
			public Item<O> nullsFirst()
			{
				super.nullsFirst();
				return this;
			}

			@Override
			public Item<O> nullsLast()
			{
				super.nullsLast();
				return this;
			}
		}

		protected static class LAG<I, O> extends AbstractAggregator<I, O>
		{
			protected final Mapper<I, ? extends O>	vop;

			protected final int						offset;

			protected final O						deft;

			public LAG(Mapper<I, ? extends O> vop, int offset, O deft)
			{
				if (vop == null)
				{
					throw new NullPointerException();
				}
				this.vop = vop;
				this.offset = Math.abs(offset);
				this.deft = deft;
			}

			@Override
			public Mapper<I, Number>[] between()
			{
				return null;
			}

			@Override
			public O express(int pos, Object acc, I[] rows, int winFrom, int winTo) throws Exception
			{
				int index = pos - offset;
				return index < 0 ? deft : vop.map(rows[index]);
			}
		}

		protected static class LAST_VALUE<I, O> extends AbstractAggregator<I, O>
		{
			protected final Mapper<I, ? extends O>	vop;

			protected final boolean					ignoreNulls;

			public LAST_VALUE(Mapper<I, ? extends O> vop, boolean ignoreNulls)
			{
				if (vop == null)
				{
					throw new NullPointerException();
				}
				this.vop = vop;
				this.ignoreNulls = ignoreNulls;
			}

			@Override
			public O update(Object acc, I[] rows, int winFrom, int winTo) throws Exception
			{
				O d = null;
				for (int i = winTo - 1; i >= winFrom; i--)
				{
					if ((d = vop.map(rows[i])) != null || !ignoreNulls)
					{
						return d;
					}
				}
				return null;
			}
		}

		protected static class LEAD<I, O> extends AbstractAggregator<I, O>
		{
			protected final Mapper<I, ? extends O>	vop;

			protected final int						offset;

			protected final O						deft;

			public LEAD(Mapper<I, ? extends O> vop, int offset, O deft)
			{
				if (vop == null)
				{
					throw new NullPointerException();
				}
				this.vop = vop;
				this.offset = Math.abs(offset);
				this.deft = deft;
			}

			@Override
			public Mapper<I, Number>[] between()
			{
				return null;
			}

			@Override
			public O express(int pos, Object acc, I[] rows, int winFrom, int winTo) throws Exception
			{
				int index = pos + offset;
				return index >= rows.length ? deft : vop.map(rows[index]);
			}
		}

		protected static class MAX<I, O extends Comparable<O>> extends AbstractAggregator<I, O>
		{
			protected final Mapper<I, ? extends O> vop;

			public MAX(Mapper<I, ? extends O> vop)
			{
				if (vop == null)
				{
					throw new NullPointerException();
				}
				this.vop = vop;
			}

			@Override
			public O update(Object acc, I[] rows, int winFrom, int winTo) throws Exception
			{
				O m = null, o = null;
				for (int i = winFrom; i < winTo; i++)
				{
					if ((o = vop.map(rows[i])) != null)
					{
						if (m == null || o.compareTo(m) > 0)
						{
							m = o;
						}
					}
				}
				return m;
			}
		}

		protected static class MIN<I, O extends Comparable<O>> extends AbstractAggregator<I, O>
		{
			protected final Mapper<I, ? extends O> vop;

			public MIN(Mapper<I, ? extends O> vop)
			{
				if (vop == null)
				{
					throw new NullPointerException();
				}
				this.vop = vop;
			}

			@Override
			public O update(Object acc, I[] rows, int winFrom, int winTo) throws Exception
			{
				O m = null, o = null;
				for (int i = winFrom; i < winTo; i++)
				{
					if ((o = vop.map(rows[i])) != null)
					{
						if (m == null || o.compareTo(m) < 0)
						{
							m = o;
						}
					}
				}
				return m;
			}
		}

		protected static class RANK<I> extends AbstractAggregator<I, Integer>
		{
			@Override
			public Mapper<I, Number>[] between()
			{
				return null;
			}

			@Override
			public Object gather(Object acc, I[] rows, int levelFrom, int levelTo) throws Exception
			{
				return levelFrom + 1;
			}

			@Override
			public Integer initial()
			{
				return 0;
			}
		}

		protected static class ROW_NUMBER<I> extends AbstractAggregator<I, Integer>
		{
			@Override
			public Mapper<I, Number>[] between()
			{
				return null;
			}

			@Override
			public Integer express(int pos, Object acc, I[] rows, int winFrom, int winTo) throws Exception
			{
				return pos + 1;
			}
		}

		protected static class SUM<I, T extends Number> extends AbstractAggregator<I, Number>
		{
			protected final Mapper<I, T> vop;

			public SUM(Mapper<I, T> vop)
			{
				if (vop == null)
				{
					throw new NullPointerException();
				}
				this.vop = vop;
			}

			@Override
			public Number update(Object acc, I[] rows, int winFrom, int winTo) throws Exception
			{
				Number sum = null, d = null;
				for (int i = winFrom; i < winTo; i++)
				{
					if ((d = vop.map(rows[i])) != null)
					{
						if (sum == null)
						{
							if (d instanceof Integer || d instanceof Short || d instanceof Byte)
							{
								sum = 0;
							}
							else if (d instanceof Double)
							{
								sum = 0.0;
							}
							else if (d instanceof BigDecimal)
							{
								sum = BigDecimal.ZERO;
							}
							else if (d instanceof Long)
							{
								sum = 0L;
							}
							else if (d instanceof Float)
							{
								sum = 0f;
							}
							else if (d instanceof BigInteger)
							{
								sum = BigInteger.ZERO;
							}
							else
							{
								sum = 0.0;
							}
						}

						if (sum instanceof Integer)
						{
							sum = sum.intValue() + d.intValue();
						}
						else if (sum instanceof Double)
						{
							sum = sum.doubleValue() + d.doubleValue();
						}
						else if (sum instanceof BigDecimal)
						{
							sum = ((BigDecimal) sum).add((BigDecimal) d);
						}
						else if (sum instanceof Long)
						{
							sum = sum.longValue() + d.longValue();
						}
						else if (sum instanceof Float)
						{
							sum = sum.floatValue() + d.floatValue();
						}
						else if (sum instanceof BigInteger)
						{
							sum = ((BigInteger) d).add((BigInteger) d);
						}
					}
				}

				return sum;
			}
		}

		public final Mapper<I, Number>	CURRENT_ROW	= new Mapper<I, Number>()
													{
														@Override
														public Number map(I el) throws Exception
														{
															return 0;
														}
													};

		public final Mapper<I, Number>	UNBOUNDED	= new Mapper<I, Number>()
													{
														@Override
														public Number map(I el) throws Exception
														{
															return null;
														}
													};

		public final Mapper<I, Number>	NULL		= new Mapper<I, Number>()
													{
														@Override
														public Number map(Object el) throws Exception
														{
															return null;
														}
													};

		@SuppressWarnings("rawtypes")
		public <T extends Comparable> Item $(final Mapper<I, T> mapper)
		{
			return new Item()
			{
				@SuppressWarnings("unchecked")
				@Override
				public Object map(Object el) throws Exception
				{
					return mapper.map((I) el);
				}
			};
		}

		public Aggregator<I, Integer> COUNT(boolean distinct, Mapper<I, ?> vop)
		{
			return new COUNT<I>(distinct, vop);
		}

		public Aggregator<I, Integer> COUNT(Mapper<I, ?> vop)
		{
			return COUNT(false, vop);
		}

		public Aggregator<I, Integer> DENSE_RANK()
		{
			return new DENSE_RANK<I>();
		}

		public <O> Aggregator<I, O> FIRST_VALUE(Mapper<I, ? extends O> vop)
		{
			return FIRST_VALUE(vop, false);
		}

		public <O> Aggregator<I, O> FIRST_VALUE(Mapper<I, ? extends O> vop, boolean ignoreNulls)
		{
			return new FIRST_VALUE<I, O>(vop, ignoreNulls);
		}

		public Mapper<I, Number> following(final BigDecimal amount)
		{
			return following(amount != null ? amount.doubleValue() : null);
		}

		public Mapper<I, Number> following(final Double amount)
		{
			return new Mapper<I, Number>()
			{
				@Override
				public Number map(I el) throws Exception
				{
					return amount != null ? Math.abs(amount) : null;
				}
			};
		}

		public Mapper<I, Number> following(final Integer amount)
		{
			return new Mapper<I, Number>()
			{
				@Override
				public Number map(I el) throws Exception
				{
					return amount != null ? Math.abs(amount) : null;
				}
			};
		}

		public <T extends Comparable<T>> Item<T> item(final T t)
		{
			return new Item<T>()
			{
				@Override
				public T map(I el) throws Exception
				{
					return t;
				}
			};
		}

		public <O> Aggregator<I, O> LAG(Mapper<I, ? extends O> vop)
		{
			return LAG(vop, 1);
		}

		public <O> Aggregator<I, O> LAG(Mapper<I, ? extends O> vop, int offset)
		{
			return LAG(vop, offset, null);
		}

		public <O> Aggregator<I, O> LAG(Mapper<I, ? extends O> vop, int offset, O deft)
		{
			return new LAG<I, O>(vop, offset, deft);
		}

		public <O> Aggregator<I, O> LAST_VALUE(Mapper<I, ? extends O> vop)
		{
			return LAST_VALUE(vop, false);
		}

		public <O> Aggregator<I, O> LAST_VALUE(Mapper<I, ? extends O> vop, boolean ignoreNulls)
		{
			return new LAST_VALUE<I, O>(vop, ignoreNulls);
		}

		public <O> Aggregator<I, O> LEAD(Mapper<I, ? extends O> vop)
		{
			return LEAD(vop, 1);
		}

		public <O> Aggregator<I, O> LEAD(Mapper<I, ? extends O> vop, int offset)
		{
			return LEAD(vop, offset, null);
		}

		public <O> Aggregator<I, O> LEAD(Mapper<I, ? extends O> vop, int offset, O deft)
		{
			return new LEAD<I, O>(vop, offset, deft);
		}

		public <O extends Comparable<O>> Aggregator<I, O> MAX(Mapper<I, ? extends O> vop)
		{
			return new MAX<I, O>(vop);
		}

		public <O extends Comparable<O>> Aggregator<I, O> MIN(Mapper<I, ? extends O> vop)
		{
			return new MIN<I, O>(vop);
		}

		public Mapper<I, Number> offset(final BigDecimal amount)
		{
			return new Mapper<I, Number>()
			{
				@Override
				public Number map(I el) throws Exception
				{
					return amount;
				}
			};
		}

		public Mapper<I, Number> offset(final Double amount)
		{
			return new Mapper<I, Number>()
			{
				@Override
				public Number map(I el) throws Exception
				{
					return amount;
				}
			};
		}

		public Mapper<I, Number> offset(final Integer amount)
		{
			return new Mapper<I, Number>()
			{
				@Override
				public Number map(I el) throws Exception
				{
					return amount;
				}
			};
		}

		public Mapper<I, Number> preceding(final BigDecimal amount)
		{
			return preceding(amount != null ? amount.doubleValue() : null);
		}

		public Mapper<I, Number> preceding(final Double amount)
		{
			return new Mapper<I, Number>()
			{
				@Override
				public Number map(I el) throws Exception
				{
					return amount != null ? -Math.abs(amount) : null;
				}
			};
		}

		public Mapper<I, Number> preceding(final Integer amount)
		{
			return new Mapper<I, Number>()
			{
				@Override
				public Number map(I el) throws Exception
				{
					return amount != null ? -Math.abs(amount) : null;
				}
			};
		}

		public Aggregator<I, Integer> RANK()
		{
			return new RANK<I>();
		}

		public Aggregator<I, Integer> ROW_NUMBER()
		{
			return new ROW_NUMBER<I>();
		}

		public <T extends Number> Aggregator<I, Number> SUM(Mapper<I, T> vop)
		{
			return new SUM<I, T>(vop);
		}
	}

	protected static interface WindowRanger<I>
	{
		/**
		 * To get the range of window. The range bound may be beyond level range
		 * since the preceding and following arguments.
		 * 
		 * @param range
		 *            the result range, from (including) to (excluding).
		 * @param rows
		 * @param from
		 * @param levelBegin
		 * @param levelEnd
		 * @throws Exception
		 */
		public void range(int[] range, I[] rows, int from, int levelBegin, int levelEnd) throws Exception;

		/**
		 * To get the end of next step.
		 * 
		 * @param rows
		 * @param from
		 *            the start point of next step (including).
		 * @param levelBegin
		 * @param levelEnd
		 * @return the end of next step (excluding).
		 * @throws Exception
		 */
		public int step(I[] rows, int from, int levelBegin, int levelEnd) throws Exception;
	}

	protected static class ZipOp<A, B> implements Converter<A, Tuple2<A, B>>
	{
		protected final Canal<B> that;

		public ZipOp(Canal<B> that)
		{
			if (that == null)
			{
				throw new NullPointerException();
			}
			this.that = that;
		}

		@Override
		public Pond<A, Tuple2<A, B>> newPond()
		{
			return new ZipPond<A, B>(that);
		}
	}

	protected static class ZipOuterOp<A, B> implements Converter<A, Tuple2<Option<A>, Option<B>>>
	{
		protected final Canal<B> that;

		public ZipOuterOp(Canal<B> that)
		{
			if (that == null)
			{
				throw new NullPointerException();
			}
			this.that = that;
		}

		@Override
		public Pond<A, Tuple2<Option<A>, Option<B>>> newPond()
		{
			return new ZipOuterPond<A, B>(that);
		}
	}

	protected static class ZipOuterPond<A, B> extends Dam<A, B, Tuple2<Option<A>, Option<B>>>
	{
		private Pond<?, B>	there;

		private boolean		hasThis;

		private boolean		hasThat;

		public ZipOuterPond(Canal<B> that)
		{
			super(that);
		}

		@Override
		public void begin()
		{
			this.there = that.build();
		}

		@Override
		public boolean hasNext()
		{
			return (hasThis = upstream().hasNext()) | (hasThat = there.hasNext());
		}

		@Override
		public Tuple2<Option<A>, Option<B>> next()
		{
			return Tuple.of(hasThis ? Option.some(upstream().next()) : Option.<A> none(),
					hasThat ? Option.some(there.next()) : Option.<B> none());
		}
	}

	protected static class ZipPond<A, B> extends Dam<A, B, Tuple2<A, B>>
	{
		private Pond<?, B> there;

		public ZipPond(Canal<B> that)
		{
			super(that);
		}

		@Override
		public void begin()
		{
			this.there = that.build();
		}

		@Override
		public boolean hasNext()
		{
			return upstream().hasNext() && there.hasNext();
		}

		@Override
		public Tuple2<A, B> next()
		{
			return Tuple.of(upstream().next(), there.next());
		}
	}

	protected static class ZipWithIndexLongOp<E> implements Converter<E, Tuple2<E, Long>>
	{
		@Override
		public Pond<E, Tuple2<E, Long>> newPond()
		{
			return new Wheel<E, Tuple2<E, Long>>()
			{
				@Override
				public Tuple2<E, Long> next()
				{
					return Tuple.of(upstream().next(), index++);
				}
			};
		}
	}

	protected static class ZipWithIndexOp<E> implements Converter<E, Tuple2<E, Integer>>
	{
		@Override
		public Pond<E, Tuple2<E, Integer>> newPond()
		{
			return new Wheel<E, Tuple2<E, Integer>>()
			{
				@Override
				public Tuple2<E, Integer> next()
				{
					return Tuple.of(upstream().next(), (int) index++);
				}
			};
		}
	}

	protected static class ZipWithPhaseOp<E> implements Converter<E, Tuple2<E, Integer>>
	{
		@Override
		public Pond<E, Tuple2<E, Integer>> newPond()
		{
			return new Creek<E, Tuple2<E, Integer>>()
			{
				private Boolean	has;

				private E		next;

				private int		head	= 1, body = -1;

				@Override
				public boolean hasNext()
				{
					if (has == null)
					{
						has = body >= 0 ? body < 2 : upstream().hasNext();
						if (has)
						{
							next = upstream().next();
							body = upstream().hasNext() ? 0 : 2;
						}
						else
						{
							body = -1;
						}
					}
					return has;
				}

				@Override
				public Tuple2<E, Integer> next()
				{
					try
					{
						return Tuple.of(next, head | body);
					}
					finally
					{
						has = null;
						head = 0;
					}
				}
			};
		}
	}

	public static final Filter<?>								NOT_NULL	= new Filter<Object>()
																			{
																				@Override
																				public boolean filter(Object el)
																						throws Exception
																				{
																					return el != null;
																				}
																			};

	public static final Expr<?, Double>							NULL		= new Expr<Object, Double>()
																			{
																				@Override
																				public Double map(Object el)
																						throws Exception
																				{
																					return null;
																				}
																			};

	public static final WindowFunctions<Map<String, Object>>	wf			= new WindowFunctions<Map<String, Object>>();

	public static final WindowFunctions<Object[]>				af			= new WindowFunctions<Object[]>();

	public static <T extends Comparable<T>> Expr<Object[], T> $(final int idx)
	{
		return ArrayCanal.$(idx);
	}

	public static <T extends Comparable<T>> Expr<Map<String, Object>, T> $(final String key)
	{
		return RowCanal.$(key);
	}

	protected static <I, O> Pond<I, O> begin(Pond<I, O> pond)
	{
		if (pond.upstream() != null)
		{
			begin(pond.upstream());
		}
		try
		{
			if (!pond.hasBegun())
			{
				pond.begin();
				pond.setBegun();
			}
		}
		catch (RuntimeException e)
		{
			throw e;
		}
		catch (Exception e)
		{
			throw new RuntimeException(e);
		}
		return pond;
	}

	public static <E> Comparator<E> comparator(List<Comparator<? super E>> cmps)
	{
		return new ComparatorsChain<E>(cmps);
	}

	@SuppressWarnings("rawtypes")
	public static <E> Comparator<? super E> comparator(Mapper<E, Comparable> mapper)
	{
		return new MappedComparator<E>(mapper);
	}

	/**
	 * Make a list of comparators.<br />
	 * The parameters could be either Mapper or Boolean.<br />
	 * The Mapper type parameter stands for a vop to extract value to be
	 * compared from a given element.<br />
	 * The Boolean type parameter means the ascending order of its previous
	 * Mapper parameter.
	 * 
	 * @param orders
	 * @return
	 */
	@SuppressWarnings({ "unchecked", "rawtypes" })
	public static <E> List<Comparator<? super E>> comparatorsOfOrders(Object... orders)
	{
		List<Comparator<? super E>> list = new ArrayList<Comparator<? super E>>();
		Comparator<? super E> cmp = null;

		for (Object o : orders)
		{
			if (o instanceof Expr<?, ?>)
			{
				if (cmp != null)
				{
					list.add(cmp);
				}
				cmp = new ExprComparator((Expr<?, ?>) o);
			}
			else if (o instanceof Mapper<?, ?>)
			{
				if (cmp != null)
				{
					list.add(cmp);
				}
				cmp = comparator((Mapper<E, Comparable>) o);
			}
			else if (o instanceof Boolean)
			{
				if (cmp != null)
				{
					boolean asc = (Boolean) o;
					list.add((Comparator<? super E>) (asc ? cmp : inverse(cmp)));
					cmp = null;
				}
			}
		}

		if (cmp != null)
		{
			list.add(cmp);
		}

		return list;
	}

	public static <I, O extends Comparable<O>> Expr<I, O> expr(final O value)
	{
		return new Expr<I, O>()
		{
			@Override
			public O map(I el) throws Exception
			{
				return value;
			}
		}.as(value);
	}

	protected static <R> WindowRanger<R> getWindowRanger(Window<R> window)
	{
		if (window.between() != null)
		{
			if (window.isByRows())
			{
				return new SlidingRowsWindowRanger<R>(window.between());
			}
			else
			{
				if (window.orderBy().length != 1)
				{
					throw new RuntimeException("Range window must specify exactly one ordering item");
				}
				return new SlidingRangeWindowRanger<R>(window.orderBy()[0], window.between());
			}
		}
		else
		{
			return new SimpleWindowRanger<R>();
		}
	}

	public static <E, K, V> Map<K, List<V>> group(Iterator<E> iter, Mapper<E, K> kop, Mapper<E, V> vop) throws Exception
	{
		Map<K, List<V>> map = new LinkedHashMap<K, List<V>>();
		E el;
		K k;
		while (iter.hasNext())
		{
			el = iter.next();
			k = kop.map(el);
			if (!map.containsKey(k))
			{
				map.put(k, new ArrayList<V>());
			}
			map.get(k).add(vop.map(el));
		}
		return map;
	}

	public static <E> Comparator<? super E> inverse(Comparator<? super E> cmp)
	{
		return new InverseComparator<E>(cmp);
	}

	public static <E> SingleUseIterable<E> iterable(Enumeration<E> enumer)
	{
		return iterable(iterator(enumer));
	}

	public static <E> SingleUseIterable<E> iterable(Iterator<E> iter)
	{
		return new SingleUseIterable<E>(iter);
	}

	public static Iterable<Matcher> iterable(Pattern regex, CharSequence text)
	{
		return new MatchFindIterable(regex, text);
	}

	public static <E> EnumerationIterator<E> iterator(Enumeration<E> enumer)
	{
		return new EnumerationIterator<E>(enumer);
	}

	public static <E> Iterator<E> iterator(Producer<E> nexter)
	{
		return new ProducedIterator<E>(nexter);
	}

	public static <D> Mapper<D, ?>[] mappers(Mapper<D, ?>... mappers)
	{
		return mappers;
	}

	/**
	 * Make a None object.<br />
	 * Call like {@code Canal.<Type>none()}
	 * 
	 * @return
	 */
	public static <E> None<E> none()
	{
		return Option.none();
	}

	public static Canal<Boolean> of(boolean[] array)
	{
		return of(array, 0);
	}

	public static Canal<Boolean> of(boolean[] array, Integer begin)
	{
		return of(array, begin, null);
	}

	public static Canal<Boolean> of(boolean[] array, Integer begin, Integer until)
	{
		return of(array, begin, until, null);
	}

	public static Canal<Boolean> of(final boolean[] array, Integer begin, Integer until, Integer step)
	{
		return new Canal<Integer>().setOperator(new IndexSourcer(array.length, begin, until, step))
				.map(new Mapper<Integer, Boolean>()
				{
					@Override
					public Boolean map(Integer i) throws Exception
					{
						return array[i];
					}
				});
	}

	public static Canal<Byte> of(byte[] array)
	{
		return of(array, 0);
	}

	public static Canal<Byte> of(byte[] array, Integer begin)
	{
		return of(array, begin, null);
	}

	public static Canal<Byte> of(byte[] array, Integer begin, Integer until)
	{
		return of(array, begin, until, null);
	}

	public static Canal<Byte> of(final byte[] array, Integer begin, Integer until, Integer step)
	{
		return new Canal<Integer>().setOperator(new IndexSourcer(array.length, begin, until, step))
				.map(new Mapper<Integer, Byte>()
				{
					@Override
					public Byte map(Integer i) throws Exception
					{
						return array[i];
					}
				});
	}

	public static Canal<Character> of(char[] array)
	{
		return of(array, 0);
	}

	public static Canal<Character> of(char[] array, Integer begin)
	{
		return of(array, begin, null);
	}

	public static Canal<Character> of(char[] array, Integer begin, Integer until)
	{
		return of(array, begin, until, null);
	}

	public static Canal<Character> of(final char[] array, Integer begin, Integer until, Integer step)
	{
		return new Canal<Integer>().setOperator(new IndexSourcer(array.length, begin, until, step))
				.map(new Mapper<Integer, Character>()
				{
					@Override
					public Character map(Integer i) throws Exception
					{
						return array[i];
					}
				});
	}

	public static Canal<Character> of(CharSequence text)
	{
		return of(text, null);
	}

	public static Canal<Character> of(CharSequence text, Integer begin)
	{
		return of(text, begin, null);
	}

	public static Canal<Character> of(CharSequence text, Integer begin, Integer until)
	{
		return of(text, begin, until, null);
	}

	public static Canal<Character> of(final CharSequence text, Integer begin, Integer until, Integer step)
	{
		return new Canal<Integer>().setOperator(new IndexSourcer(text.length(), begin, until, step))
				.map(new Mapper<Integer, Character>()
				{
					@Override
					public Character map(Integer i) throws Exception
					{
						return text.charAt(i);
					}
				});
	}

	public static Canal<Double> of(double[] array)
	{
		return of(array, 0);
	}

	public static Canal<Double> of(double[] array, Integer begin)
	{
		return of(array, begin, null);
	}

	public static Canal<Double> of(double[] array, Integer begin, Integer until)
	{
		return of(array, begin, until, null);
	}

	public static Canal<Double> of(final double[] array, Integer begin, Integer until, Integer step)
	{
		return new Canal<Integer>().setOperator(new IndexSourcer(array.length, begin, until, step))
				.map(new Mapper<Integer, Double>()
				{
					@Override
					public Double map(Integer i) throws Exception
					{
						return array[i];
					}
				});
	}

	public static <E> Canal<E> of(E[] array)
	{
		return of(array, 0);
	}

	public static <E> Canal<E> of(E[] array, Integer begin)
	{
		return of(array, begin, null);
	}

	public static <E> Canal<E> of(E[] array, Integer begin, Integer until)
	{
		return of(array, begin, until, null);
	}

	public static <E> Canal<E> of(final E[] array, Integer begin, Integer until, Integer step)
	{
		return new Canal<Integer>().setOperator(new IndexSourcer(array.length, begin, until, step))
				.map(new Mapper<Integer, E>()
				{
					@Override
					public E map(Integer i) throws Exception
					{
						return array[i];
					}
				});
	}

	public static Canal<Float> of(float[] array)
	{
		return of(array, 0);
	}

	public static Canal<Float> of(float[] array, Integer begin)
	{
		return of(array, begin, null);
	}

	public static Canal<Float> of(float[] array, Integer begin, Integer until)
	{
		return of(array, begin, until, null);
	}

	public static Canal<Float> of(final float[] array, Integer begin, Integer until, Integer step)
	{
		return new Canal<Integer>().setOperator(new IndexSourcer(array.length, begin, until, step))
				.map(new Mapper<Integer, Float>()
				{
					@Override
					public Float map(Integer i) throws Exception
					{
						return array[i];
					}
				});
	}

	public static Canal<Integer> of(int[] array)
	{
		return of(array, 0);
	}

	public static Canal<Integer> of(int[] array, Integer begin)
	{
		return of(array, begin, null);
	}

	public static Canal<Integer> of(int[] array, Integer begin, Integer until)
	{
		return of(array, begin, until, null);
	}

	public static Canal<Integer> of(final int[] array, Integer begin, Integer until, Integer step)
	{
		return new Canal<Integer>().setOperator(new IndexSourcer(array.length, begin, until, step))
				.map(new Mapper<Integer, Integer>()
				{
					@Override
					public Integer map(Integer i) throws Exception
					{
						return array[i];
					}
				});
	}

	@SuppressWarnings("unchecked")
	public static <E> Canal<E> of(Iterable<? extends E> iter)
	{
		return iter instanceof Canal ? (Canal<E>) iter //
				: new Canal<E>().setOperator(new IterableSourcer<E>((Iterable<E>) iter));
	}

	public static PairCanal<String, Object> of(JSON json)
	{
		return new Canal<JSON.Pair>() //
				.setOperator(new IterableSourcer<JSON.Pair>(json.pairs())) //
				.map(new Mapper<JSON.Pair, Tuple2<String, Object>>()
				{
					@Override
					public Tuple2<String, Object> map(Pair el)
					{
						return Tuple.of(el.key, el.val());
					}
				}).toPair();
	}

	public static Canal<Long> of(long[] array)
	{
		return of(array, 0);
	}

	public static Canal<Long> of(long[] array, Integer begin)
	{
		return of(array, begin, null);
	}

	public static Canal<Long> of(long[] array, Integer begin, Integer until)
	{
		return of(array, begin, until, null);
	}

	public static Canal<Long> of(final long[] array, Integer begin, Integer until, Integer step)
	{
		return new Canal<Integer>().setOperator(new IndexSourcer(array.length, begin, until, step))
				.map(new Mapper<Integer, Long>()
				{
					@Override
					public Long map(Integer i) throws Exception
					{
						return array[i];
					}
				});
	}

	public static <K, V> PairCanal<K, V> of(Map<? extends K, ? extends V> map)
	{
		return new Canal<Entry<K, V>>() //
				.setOperator(new IterablePairSourcer<K, V>(map.entrySet())) //
				.map(new Mapper<Entry<K, V>, Tuple2<K, V>>()
				{
					@Override
					public Tuple2<K, V> map(Entry<K, V> el)
					{
						return Tuple.of(el.getKey(), el.getValue());
					}
				}).toPair();
	}

	public static Canal<Matcher> of(Pattern regex, CharSequence text)
	{
		return of(iterable(regex, text));
	}

	@SuppressWarnings("unchecked")
	public static <E> Canal<E> of(Producer<? extends E> spring)
	{
		return new Canal<E>().setOperator(new GeneratedSourcer<E>((Producer<E>) spring));
	}

	public static Canal<Short> of(short[] array)
	{
		return of(array, 0);
	}

	public static Canal<Short> of(short[] array, Integer begin)
	{
		return of(array, begin, null);
	}

	public static Canal<Short> of(short[] array, Integer begin, Integer until)
	{
		return of(array, begin, until, null);
	}

	public static Canal<Short> of(final short[] array, Integer begin, Integer until, Integer step)
	{
		return new Canal<Integer>().setOperator(new IndexSourcer(array.length, begin, until, step))
				.map(new Mapper<Integer, Short>()
				{
					@Override
					public Short map(Integer i) throws Exception
					{
						return array[i];
					}
				});
	}

	public static <E> Option<E> option(E value)
	{
		return Option.Of(value);
	}

	/**
	 * Make an Iterable object range between {@code begin}(inclusive) and
	 * {@code until}(exclusive) increase by {@code 1}.
	 * 
	 * @param begin
	 * @param until
	 * @return
	 */
	public static Iterable<BigDecimal> range(BigDecimal begin, BigDecimal until)
	{
		return range(begin, until, BigDecimal.ONE);
	}

	/**
	 * Make an Iterable object range between {@code begin}(inclusive) and
	 * {@code until}(exclusive) increase by {@code step}.
	 * 
	 * @param begin
	 * @param until
	 * @param step
	 * @return
	 */
	public static Iterable<BigDecimal> range(final BigDecimal begin, final BigDecimal until, final BigDecimal step)
	{
		if (step.compareTo(BigDecimal.ZERO) == 0)
		{
			throw new IllegalArgumentException("step cannot be 0");
		}
		else if (begin.compareTo(until) == 0)
		{
			return Collections.emptyList();
		}
		final boolean asc = begin.compareTo(until) < 0, inc = step.compareTo(BigDecimal.ZERO) > 0;
		return new Iterable<BigDecimal>()
		{
			@Override
			public Iterator<BigDecimal> iterator()
			{
				return new Iterator<BigDecimal>()
				{
					private BigDecimal value = begin;

					@Override
					public boolean hasNext()
					{
						if (asc)
						{
							return inc && value.compareTo(until) < 0;
						}
						else
						{
							return !inc && value.compareTo(until) > 0;
						}
					}

					@Override
					public BigDecimal next()
					{
						try
						{
							return value;
						}
						finally
						{
							value = value.add(step);
						}
					}

					@Override
					public void remove()
					{
						throw new UnsupportedOperationException();
					}
				};
			}
		};
	}

	/**
	 * Make an Iterable object range between {@code begin}(inclusive) and
	 * {@code until}(exclusive) increase by {@code 1}.
	 * 
	 * @param begin
	 * @param until
	 * @return
	 */
	public static Iterable<Double> range(double begin, double until)
	{
		return range(begin, until, 1.0);
	}

	/**
	 * Make an Iterable object range between {@code begin}(inclusive) and
	 * {@code until}(exclusive) increase by {@code step}.
	 * 
	 * @param begin
	 * @param until
	 * @param step
	 * @return
	 */
	public static Iterable<Double> range(final double begin, final double until, final double step)
	{
		if (step == 0)
		{
			throw new IllegalArgumentException("step cannot be 0");
		}
		else if (begin == until)
		{
			return Collections.emptyList();
		}
		final boolean asc = begin < until, inc = step > 0;
		return new Iterable<Double>()
		{
			@Override
			public Iterator<Double> iterator()
			{
				return new Iterator<Double>()
				{
					private double value = begin;

					@Override
					public boolean hasNext()
					{
						if (asc)
						{
							return inc && value < until;
						}
						else
						{
							return !inc && value > until;
						}
					}

					@Override
					public Double next()
					{
						try
						{
							return value;
						}
						finally
						{
							value += step;
						}
					}

					@Override
					public void remove()
					{
						throw new UnsupportedOperationException();
					}
				};
			}
		};
	}

	/**
	 * Make an Iterable object range between {@code begin}(inclusive) and
	 * {@code until}(exclusive) increase by {@code 1}.
	 * 
	 * @param begin
	 * @param until
	 * @return
	 */
	public static Iterable<Integer> range(int begin, int until)
	{
		return range(begin, until, 1);
	}

	/**
	 * Make an Iterable object range between {@code begin}(inclusive) and
	 * {@code until}(exclusive) increase by {@code step}.
	 * 
	 * @param begin
	 * @param until
	 * @param step
	 * @return
	 */
	public static Iterable<Integer> range(final int begin, final int until, final int step)
	{
		if (step == 0)
		{
			throw new IllegalArgumentException("step cannot be 0");
		}
		else if (begin == until)
		{
			return Collections.emptyList();
		}
		final boolean asc = begin < until, inc = step > 0;
		return new Iterable<Integer>()
		{
			@Override
			public Iterator<Integer> iterator()
			{
				return new Iterator<Integer>()
				{
					private int value = begin;

					@Override
					public boolean hasNext()
					{
						if (asc)
						{
							return inc && value < until;
						}
						else
						{
							return !inc && value > until;
						}
					}

					@Override
					public Integer next()
					{
						try
						{
							return value;
						}
						finally
						{
							value += step;
						}
					}

					@Override
					public void remove()
					{
						throw new UnsupportedOperationException();
					}
				};
			}
		};
	}

	/**
	 * Make an Iterable object range between {@code begin}(inclusive) and
	 * {@code until}(exclusive) increase by {@code 1}.
	 * 
	 * @param begin
	 * @param until
	 * @return
	 */
	public static Iterable<Long> range(long begin, long until)
	{
		return range(begin, until, 1L);
	}

	/**
	 * Make an Iterable object range between {@code begin}(inclusive) and
	 * {@code until}(exclusive) increase by {@code step}.
	 * 
	 * @param begin
	 * @param until
	 * @param step
	 * @return
	 */
	public static Iterable<Long> range(final long begin, final long until, final long step)
	{
		if (step == 0)
		{
			throw new IllegalArgumentException("step cannot be 0");
		}
		else if (begin == until)
		{
			return Collections.emptyList();
		}
		final boolean asc = begin < until, inc = step > 0;
		return new Iterable<Long>()
		{
			@Override
			public Iterator<Long> iterator()
			{
				return new Iterator<Long>()
				{
					private long value = begin;

					@Override
					public boolean hasNext()
					{
						if (asc)
						{
							return inc && value < until;
						}
						else
						{
							return !inc && value > until;
						}
					}

					@Override
					public Long next()
					{
						try
						{
							return value;
						}
						finally
						{
							value += step;
						}
					}

					@Override
					public void remove()
					{
						throw new UnsupportedOperationException();
					}
				};
			}
		};
	}

	/**
	 * Make an Iterable object range between {@code begin}(inclusive) and
	 * {@code end}(inclusive) increase by {@code 1}.
	 * 
	 * @param begin
	 * @param end
	 * @return
	 */
	public static Iterable<BigDecimal> rangeTo(BigDecimal begin, BigDecimal end)
	{
		return range(begin, end, BigDecimal.ONE);
	}

	/**
	 * Make an Iterable object range between {@code begin}(inclusive) and
	 * {@code end}(inclusive) increase by {@code step}.
	 * 
	 * @param begin
	 * @param end
	 * @param step
	 * @return
	 */
	public static Iterable<BigDecimal> rangeTo(final BigDecimal begin, final BigDecimal end, final BigDecimal step)
	{
		if (step.compareTo(BigDecimal.ZERO) == 0)
		{
			throw new IllegalArgumentException("step cannot be 0");
		}
		int cmp = begin.compareTo(end);
		if (cmp == 0)
		{
			return Collections.singletonList(begin);
		}
		final boolean asc = cmp < 0, inc = step.compareTo(BigDecimal.ZERO) > 0;
		return new Iterable<BigDecimal>()
		{
			@Override
			public Iterator<BigDecimal> iterator()
			{
				return new Iterator<BigDecimal>()
				{
					private BigDecimal value = begin;

					@Override
					public boolean hasNext()
					{
						if (asc)
						{
							return inc && value.compareTo(end) <= 0;
						}
						else
						{
							return !inc && value.compareTo(end) >= 0;
						}
					}

					@Override
					public BigDecimal next()
					{
						try
						{
							return value;
						}
						finally
						{
							value = value.add(step);
						}
					}

					@Override
					public void remove()
					{
						throw new UnsupportedOperationException();
					}
				};
			}
		};
	}

	/**
	 * Make an Iterable object range between {@code begin}(inclusive) and
	 * {@code end}(inclusive) increase by {@code 1}.
	 * 
	 * @param begin
	 * @param end
	 * @return
	 */
	public static Iterable<Double> rangeTo(double begin, double end)
	{
		return rangeTo(begin, end, 1);
	}

	/**
	 * Make an Iterable object range between {@code begin}(inclusive) and
	 * {@code end}(inclusive) increase by {@code step}.
	 * 
	 * @param begin
	 * @param end
	 * @param step
	 * @return
	 */
	public static Iterable<Double> rangeTo(final double begin, final double end, final double step)
	{
		if (step == 0)
		{
			throw new IllegalArgumentException("step cannot be 0");
		}
		else if (begin == end)
		{
			return Collections.singletonList(begin);
		}
		final boolean asc = begin < end, inc = step > 0;
		return new Iterable<Double>()
		{
			@Override
			public Iterator<Double> iterator()
			{
				return new Iterator<Double>()
				{
					private double value = begin;

					@Override
					public boolean hasNext()
					{
						if (asc)
						{
							return inc && value <= end;
						}
						else
						{
							return !inc && value >= end;
						}
					}

					@Override
					public Double next()
					{
						try
						{
							return value;
						}
						finally
						{
							value += step;
						}
					}

					@Override
					public void remove()
					{
						throw new UnsupportedOperationException();
					}
				};
			}
		};
	}

	/**
	 * Make an Iterable object range between {@code begin}(inclusive) and
	 * {@code end}(inclusive) increase by {@code 1}.
	 * 
	 * @param begin
	 * @param end
	 * @return
	 */
	public static Iterable<Integer> rangeTo(int begin, int end)
	{
		return rangeTo(begin, end, 1);
	}

	/**
	 * Make an Iterable object range between {@code begin}(inclusive) and
	 * {@code end}(inclusive) increase by {@code step}.
	 * 
	 * @param begin
	 * @param end
	 * @param step
	 * @return
	 */
	public static Iterable<Integer> rangeTo(final int begin, final int end, final int step)
	{
		if (step == 0)
		{
			throw new IllegalArgumentException("step cannot be 0");
		}
		else if (begin == end)
		{
			return Collections.singletonList(begin);
		}
		final boolean asc = begin < end, inc = step > 0;
		return new Iterable<Integer>()
		{
			@Override
			public Iterator<Integer> iterator()
			{
				return new Iterator<Integer>()
				{
					private int value = begin;

					@Override
					public boolean hasNext()
					{
						if (asc)
						{
							return inc && value <= end;
						}
						else
						{
							return !inc && value >= end;
						}
					}

					@Override
					public Integer next()
					{
						try
						{
							return value;
						}
						finally
						{
							value += step;
						}
					}

					@Override
					public void remove()
					{
						throw new UnsupportedOperationException();
					}
				};
			}
		};
	}

	/**
	 * Make an Iterable object range between {@code begin}(inclusive) and
	 * {@code end}(inclusive) increase by {@code 1}.
	 * 
	 * @param begin
	 * @param end
	 * @return
	 */
	public static Iterable<Long> rangeTo(long begin, long end)
	{
		return rangeTo(begin, end, 1);
	}

	/**
	 * Make an Iterable object range between {@code begin}(inclusive) and
	 * {@code end}(inclusive) increase by {@code step}.
	 * 
	 * @param begin
	 * @param end
	 * @param step
	 * @return
	 */
	public static Iterable<Long> rangeTo(final long begin, final long end, final long step)
	{
		if (step == 0)
		{
			throw new IllegalArgumentException("step cannot be 0");
		}
		else if (begin == end)
		{
			return Collections.singletonList(begin);
		}
		final boolean asc = begin < end, inc = step > 0;
		return new Iterable<Long>()
		{
			@Override
			public Iterator<Long> iterator()
			{
				return new Iterator<Long>()
				{
					private long value = begin;

					@Override
					public boolean hasNext()
					{
						if (asc)
						{
							return inc && value <= end;
						}
						else
						{
							return !inc && value >= end;
						}
					}

					@Override
					public Long next()
					{
						try
						{
							return value;
						}
						finally
						{
							value += step;
						}
					}

					@Override
					public void remove()
					{
						throw new UnsupportedOperationException();
					}
				};
			}
		};
	}

	/**
	 * To generate a Comparable object which has reverse ordering.
	 * 
	 * @param data
	 * @return
	 */
	@SuppressWarnings({ "rawtypes", "unchecked" })
	public static Comparable<?> reverse(Comparable<?> data)
	{
		return new ReverseComparable(data);
	}

	public static <E> Some<E> some(E value)
	{
		return Option.some(value);
	}

	public static <E> List<Iterable<E>> stratify(Iterable<E> data, Comparator<? super E> cmp)
	{
		List<Iterable<E>> res = new ArrayList<Iterable<E>>();

		E last = null;
		int c = 0;
		List<E> lvl = null;

		for (E el : Canal.of(data).sortWith(cmp))
		{
			if (lvl != null)
			{
				c = cmp.compare(last, el);
			}

			if (c != 0 || lvl == null)
			{
				lvl = new ArrayList<E>();
				res.add(lvl);
			}

			lvl.add(el);

			last = el;
		}

		return res;
	}

	public static <E> Try<E> Try(Producer<E> something)
	{
		try
		{
			return new Success<E>(something.produce());
		}
		catch (Throwable err)
		{
			return new Failure<E>(err);
		}
	}

	private Canal<?>		upstream;

	private Operator<?, D>	operator;

	protected Pond<?, D> build()
	{
		return begin(build(null));
	}

	@SuppressWarnings("unchecked")
	protected <U> Pond<U, D> build(Pond<D, ?> down)
	{
		Pond<U, D> pond = (Pond<U, D>) this.newPond();

		if (down != null)
		{
			down.upstream(pond);
		}

		if (this.getUpstream() != null // The upstream of source is null
				&& (down == null //
						|| down.upstream() == pond // CachePond keep upstream
				))
		{
			this.<U> getUpstream().build(pond);
		}

		return pond;
	}

	/**
	 * Cache the elements passed by this operator.
	 * 
	 * @return
	 */
	public Canal<D> cache()
	{
		return this.follow(new CacheOp<D>());
	}

	/**
	 * Make Cartesian product result against another given {@code Canal<?,N>}.
	 * 
	 * @param that
	 * @return
	 */
	public <N> PairCanal<D, N> cartesian(Canal<N> that)
	{
		return this.follow(new CartesianOp<D, N>(that)).toPair();
	}

	/**
	 * Collect elements into a Collection.
	 * 
	 * @return
	 */
	public Collection<D> collect()
	{
		return this.collect(null);
	}

	/**
	 * Collect elements into a given Collection.
	 * 
	 * @param result
	 *            The result Collection.
	 * @return
	 */
	public Collection<D> collect(Collection<D> result)
	{
		return this.follow(new CollectOp<D>(result)).evaluate();
	}

	/**
	 * Collect elements into a JSAN.
	 * 
	 * @return
	 */
	public JSAN collectAsJSAN()
	{
		return this.collectAsJSAN(new JSAN());
	}

	/**
	 * Collect elements into a given JSAN.
	 * 
	 * @param jsan
	 *            The result JSAN.
	 * @return
	 */
	public JSAN collectAsJSAN(JSAN jsan)
	{
		return (jsan != null ? jsan : new JSAN()).addAll(this);
	}

	/**
	 * Collect elements into a List.
	 * 
	 * @return
	 */
	public List<D> collectAsList()
	{
		return this.collectAsList(null);
	}

	/**
	 * Collect elements into a given List.
	 * 
	 * @param list
	 *            The result List.
	 * @return
	 */
	public List<D> collectAsList(List<D> list)
	{
		return (List<D>) this.collect(list != null ? list : new ArrayList<D>());
	}

	/**
	 * Collect elements into a given map.<br />
	 * It assumes that the upstream is a pair Canal.
	 * 
	 * @param result
	 *            The result map.
	 * @return
	 */
	public <K, V> Map<K, V> collectAsMap(Map<K, V> result)
	{
		return this.collectAsMap(result, null, null);
	}

	/**
	 * Collect elements into a given map with a given KOP and VOP.
	 * 
	 * @param result
	 *            The result map.
	 * @param kop
	 *            {@code (D data)->K key} the "key of pair" recognizer.
	 * @param vop
	 *            {@code (D data)->V value} the "value of pair" recognizer.
	 * @return
	 */
	public <K, V> Map<K, V> collectAsMap(Map<K, V> result, Mapper<D, K> kop, Mapper<D, V> vop)
	{
		return this.follow(new CollectAsMapOp<D, K, V>(result, kop, vop)).evaluate();
	}

	/**
	 * Collect elements into a Set.
	 * 
	 * @return
	 */
	public Set<D> collectAsSet()
	{
		return this.collectAsSet(null);
	}

	/**
	 * Collect elements into a given Set.
	 * 
	 * @param set
	 *            The result Set.
	 * @return
	 */
	public Set<D> collectAsSet(Set<D> set)
	{
		return (Set<D>) this.collect(set != null ? set : new LinkedHashSet<D>());
	}

	/**
	 * Count the number of elements.
	 * 
	 * @return
	 */
	public int count()
	{
		return this.follow(new CountOp<D>()).evaluate();
	}

	/**
	 * Count the number each key into a given result map.<br />
	 * It assumes that the upstream is a pair Canal.
	 * 
	 * @param result
	 * @return
	 */
	public <K> Map<K, Integer> countByKey(Map<K, Integer> result)
	{
		return countByKey(result, null);
	}

	/**
	 * 
	 * Count the number each key into a given result map with a given KOP.<br />
	 * 
	 * @param result
	 * @param kop
	 * @return
	 */
	public <K> Map<K, Integer> countByKey(Map<K, Integer> result, Mapper<D, K> kop)
	{
		return this.follow(new CountByKeyOp<D, K>(result, kop)).evaluate();
	}

	/**
	 * Count the number of each element.
	 * 
	 * @return
	 */
	public Map<D, Integer> countByValue()
	{
		return countByValue(null);
	}

	/**
	 * Count the number of each element into a given result map.
	 * 
	 * @param result
	 * @return
	 */
	public Map<D, Integer> countByValue(Map<D, Integer> result)
	{
		return this.follow(new CountByValueOp<D>(result)).evaluate();
	}

	/**
	 * Count the number of elements.
	 * 
	 * @return
	 */
	public long countLong()
	{
		return this.follow(new CountLongOp<D>()).evaluate();
	}

	/**
	 * Remove duplicate elements.
	 * 
	 * @return
	 */
	public Canal<D> distinct()
	{
		return this.distinct((HashedEquality<D>) null);
	}

	/**
	 * Remove duplicate elements with a given {@link HashedEquality}.
	 * 
	 * @param eql
	 * @return
	 */
	public Canal<D> distinct(HashedEquality<? super D> eql)
	{
		return this.follow(new DistinctOp<D>(eql));
	}

	/**
	 * Remove duplicate elements with a HashedEquality against the value defined
	 * by the extractor.
	 * 
	 * @param xtr
	 *            value extractor.
	 * @return
	 */
	public Canal<D> distinct(Mapper<? super D, ?> xtr)
	{
		return this.distinct(PartialHashedEquality.of(xtr));
	}

	@SuppressWarnings("unchecked")
	protected <T> T evaluate()
	{
		return ((Terminal<?, T>) this.build()).get();
	}

	/**
	 * Filter the elements.
	 * 
	 * @param pred
	 *            {@code (D data)->boolean} returns true if and only if the
	 *            element need to be passed to the downstream.
	 * @return
	 */
	public Canal<D> filter(Filter<? super D> pred)
	{
		return this.follow(new FilterOp<D>(pred));
	}

	/**
	 * Get the first element.
	 * 
	 * @return
	 */
	public Option<D> first()
	{
		return first(new Filter<D>()
		{
			@Override
			public boolean filter(D element)
			{
				return true;
			}
		});
	}

	/**
	 * Get the first element that satisfied the given predicate.
	 * 
	 * @param filter
	 *            {@code (D data)->boolean}
	 * @return
	 */
	public Option<D> first(Filter<? super D> filter)
	{
		return this.follow(new FirstOp<D>(filter)).evaluate();
	}

	/**
	 * Map each element into a flat result.
	 * 
	 * @param mapper
	 *            {@code (D data)->Iterable<V>}
	 * @return
	 */
	public <V> Canal<V> flatMap(Mapper<? super D, ? extends Iterable<? extends V>> mapper)
	{
		return this.follow(new FlatMapOp<D, V>(mapper));
	}

	/**
	 * Fold each element with a given initial value until the condition
	 * satisfied.
	 * 
	 * @param init
	 *            {@code ()->R res} a result initializer called on the first
	 *            fold.
	 * @param folder
	 *            {@code (R res,D data)->R res} a fold reducer.
	 * @param until
	 *            the stop condition.
	 * @return Some(res) if and only if at least one element be folded and the
	 *         condition satisfied, otherwise None will be returned.
	 */
	public <R> Option<R> fold(Producer<R> init, Reducer<D, R> folder, Filter<R> until)
	{
		return this.follow(new FoldUntilOp<D, R>(init, folder, until)).evaluate();
	}

	/**
	 * Fold each element with a given initial value.
	 * 
	 * @param init
	 * @param folder
	 *            {@code (R res,D data)->R res} a fold reducer.
	 * @return
	 */
	public <R> R fold(R init, Reducer<D, R> folder)
	{
		return this.follow(new FoldOp<D, R>(init, folder)).evaluate();
	}

	protected <N> Canal<N> follow(Operator<D, N> op)
	{
		return new Canal<N>().setUpstream(this).setOperator(op);
	}

	/**
	 * Determine whether all the data meet the condition. {@code true} will be
	 * returned if this Canal was empty.
	 * 
	 * @param cond
	 * @return
	 */
	public boolean forall(Filter<? super D> cond)
	{
		return this.forall(cond, true);
	}

	/**
	 * Determine whether all the data meet the condition. If {@code allowEmpty}
	 * parameter was {@code false} and this Canal was empty, then {@code false}
	 * will be returned.
	 * 
	 * @param cond
	 * @param allowEmpty
	 * @return
	 */
	public boolean forall(Filter<? super D> cond, boolean allowEmpty)
	{
		return this.follow(new ForallOp<D>(cond, allowEmpty)).evaluate();
	}

	/**
	 * Determine whether any data in this Canal meet the condition.
	 * 
	 * @param cond
	 * @return
	 */
	public boolean forany(Filter<? super D> cond)
	{
		return this.first(cond).given();
	}

	/**
	 * Take action on each element.
	 * 
	 * @param action
	 *            {@code (D data)->void} the action to be applied to each
	 *            element.
	 */
	public void foreach(Action<? super D> action)
	{
		this.follow(new ForeachOp<D>(action)).evaluate();
	}

	/**
	 * Full join with another Canal.
	 * 
	 * @param that
	 *            the data on right side.
	 * @param kol
	 *            {@code (D data)->K key} the kop of left.
	 * @param kor
	 *            {@code (R data)->K key} the kop of right.
	 * @return
	 */
	protected <R, K, M, N> Canal<Tuple2<K, Tuple2<Option<M>, Option<N>>>> fullJoin(Canal<R> that, Mapper<D, K> kol,
			Mapper<R, K> kor)
	{
		return fullJoin(that, kol, kor, new DefaultVop<D, M>(), new DefaultVop<R, N>());
	}

	/**
	 * Full join with another Canal.
	 * 
	 * @param that
	 *            the data on right side.
	 * @param kol
	 *            {@code (D data)->K key} the kop of left.
	 * @param kor
	 *            {@code (R data)->K key} the kop of right.
	 * @param vol
	 *            {@code (D data)->M value} the vop of left.
	 * @param vor
	 *            {@code (R data)->N value} the vop of right.
	 * @return
	 */
	public <R, K, M, N> Canal<Tuple2<K, Tuple2<Option<M>, Option<N>>>> fullJoin(Canal<R> that, Mapper<D, K> kol,
			Mapper<R, K> kor, Mapper<D, M> vol, Mapper<R, N> vor)
	{
		return this.follow(new FullJoinOp<D, R, K, M, N>(that, kol, kor, vol, vor));
	}

	protected Operator<?, D> getOperator()
	{
		return operator;
	}

	@SuppressWarnings("unchecked")
	protected <U> Canal<U> getUpstream()
	{
		return (Canal<U>) upstream;
	}

	/**
	 * Gather each element into correspondent group identified by same key.
	 * 
	 * @param kop
	 *            {@code (D data)->K key} the kop of data.
	 * @return
	 */
	public <K> PairCanal<K, Canal<D>> groupBy(Mapper<D, K> kop)
	{
		return groupBy(kop, new SelfMapper<D>());
	}

	/**
	 * Gather each value into correspondent group identified by same key.
	 * 
	 * @param kop
	 *            {@code (D data)->K key} the kop of data.
	 * @param vop
	 *            {@code (D data)->V value} the vop of data.
	 * @return
	 */
	public <K, V> PairCanal<K, Canal<V>> groupBy(Mapper<D, K> kop, Mapper<D, V> vop)
	{
		return this.follow(new GroupByOp<D, K, V>(kop, vop)).toPair();
	}

	/**
	 * Pass the element that both in this and that Canal to the downstream.
	 * 
	 * @param that
	 * @return
	 */
	public Canal<D> intersection(Canal<? extends D> that)
	{
		return intersection(that, (HashedEquality<? super D>) null);
	}

	/**
	 * Pass the element that both in this and that Canal to the downstream.
	 * 
	 * @param that
	 * @param eql
	 * @return
	 */
	public Canal<D> intersection(Canal<? extends D> that, HashedEquality<? super D> eql)
	{
		return this.follow(new IntersectionOp<D>(that, eql));
	}

	/**
	 * Pass the element that both in this and that Canal to the downstream.
	 * 
	 * @param that
	 * @param xtr
	 * @return
	 */
	public Canal<D> intersection(Canal<? extends D> that, Mapper<? super D, ?> xtr)
	{
		return this.intersection(that, PartialHashedEquality.of(xtr));
	}

	/**
	 * To determine whether this Canal meet the condition or not. Return
	 * {@code Option.some(this)} if meet, otherwise {@code Option.none()} will
	 * be returned.
	 * 
	 * @param cond
	 * @return
	 */
	public Option<Canal<D>> is(Filter<? super Canal<D>> cond)
	{
		try
		{
			return cond.filter(this) ? Option.some(this) : Option.<Canal<D>> none();
		}
		catch (RuntimeException e)
		{
			throw e;
		}
		catch (Exception e)
		{
			throw new RuntimeException(e);
		}
	}

	@Override
	public Iterator<D> iterator()
	{
		return this.build();
	}

	/**
	 * Inner join with another Canal.
	 * 
	 * @param that
	 *            the data on right side.
	 * @param kol
	 *            {@code (D data)->K key} the kop of left.
	 * @param kor
	 *            {@code (R data)->K key} the kop of right.
	 * @return
	 */
	protected <R, K, M, N> Canal<Tuple2<K, Tuple2<M, N>>> join(Canal<R> that, Mapper<D, K> kol, Mapper<R, K> kor)
	{
		return join(that, kol, kor, new DefaultVop<D, M>(), new DefaultVop<R, N>());
	}

	/**
	 * Inner join with another Canal.
	 * 
	 * @param that
	 *            the data on right side.
	 * @param kol
	 *            {@code (D data)->K key} the kop of left.
	 * @param kor
	 *            {@code (R data)->K key} the kop of right.
	 * @param vol
	 *            {@code (D data)->M value} the vop of left.
	 * @param vor
	 *            {@code (R data)->N value} the vop of right.
	 * @return
	 */
	public <R, K, M, N> Canal<Tuple2<K, Tuple2<M, N>>> join(Canal<R> that, Mapper<D, K> kol, Mapper<R, K> kor,
			Mapper<D, M> vol, Mapper<R, N> vor)
	{
		return this.follow(new InnerJoinOp<D, R, K, M, N>(that, kol, kor, vol, vor));
	}

	/**
	 * Map each element into {@code Tuple2<K,O>}. The first element is the key
	 * defined by kop.
	 * 
	 * @param kop
	 *            {@code (D data)->K key} the kop of data.
	 * @return
	 */
	public <K> PairCanal<K, D> keyBy(final Mapper<D, K> kop)
	{
		return this.map(new Mapper<D, Tuple2<K, D>>()
		{
			@Override
			public Tuple2<K, D> map(D key) throws Exception
			{
				return Tuple.of(kop.map(key), key);
			}
		}).toPair();
	}

	/**
	 * Get the last element.
	 * 
	 * @return
	 */
	public Option<D> last()
	{
		return last(new Filter<D>()
		{
			@Override
			public boolean filter(D element)
			{
				return true;
			}
		});
	}

	/**
	 * Get the last element that satisfied the given predicate.
	 * 
	 * @param filter
	 *            {@code (D data)->boolean}
	 * @return
	 */
	public Option<D> last(Filter<? super D> filter)
	{
		return this.follow(new LastOp<D>(filter)).evaluate();
	}

	/**
	 * Left join with another Canal.
	 * 
	 * @param that
	 *            the data on right side.
	 * @param kol
	 *            {@code (D data)->K key} the kop of left.
	 * @param kor
	 *            {@code (R data)->K key} the kop of right.
	 * @return
	 */
	protected <R, K, M, N> Canal<Tuple2<K, Tuple2<M, Option<N>>>> leftJoin(Canal<R> that, Mapper<D, K> kol,
			Mapper<R, K> kor)
	{
		return leftJoin(that, kol, kor, new DefaultVop<D, M>(), new DefaultVop<R, N>());
	}

	/**
	 * Left join with another Canal.
	 * 
	 * @param that
	 *            the data on right side.
	 * @param kol
	 *            {@code (D data)->K key} the kop of left.
	 * @param kor
	 *            {@code (R data)->K key} the kop of right.
	 * @param vol
	 *            {@code (D data)->M value} the vop of left.
	 * @param vor
	 *            {@code (R data)->N value} the vop of right.
	 * @return
	 */
	public <R, K, M, N> Canal<Tuple2<K, Tuple2<M, Option<N>>>> leftJoin(Canal<R> that, Mapper<D, K> kol,
			Mapper<R, K> kor, Mapper<D, M> vol, Mapper<R, N> vor)
	{
		return this.follow(new LeftJoinOp<D, R, K, M, N>(that, kol, kor, vol, vor));
	}

	/**
	 * Pass at most {@code limit} elements to downstream.
	 * 
	 * @param limit
	 * @return
	 */
	public Canal<D> limit(int limit)
	{
		return this.follow(new LimitOp<D>(limit));
	}

	/**
	 * Map each element.
	 * 
	 * @param mapper
	 *            {@code (D data)->V value}
	 * @return
	 */
	public <V> Canal<V> map(Mapper<? super D, ? extends V> mapper)
	{
		return this.follow(new MapOp<D, V>(mapper));
	}

	/**
	 * Cast each element to the given class or null if not instance of target
	 * class.
	 * 
	 * @param cls
	 * @return
	 */
	public <V> Canal<V> mapCast(final Class<? extends V> cls)
	{
		if (cls == null)
		{
			throw new NullPointerException();
		}
		return this.map(new Mapper<D, V>()
		{
			@Override
			public V map(D el) throws Exception
			{
				return Tools.as(el, cls);
			}
		});
	}

	/**
	 * Cast each element to the given class and filter out the elements that
	 * could not be casted to the target class.
	 * 
	 * @param cls
	 * @return
	 */
	public <V> Canal<V> mapCasted(final Class<? extends V> cls)
	{
		return this.mapCast(cls).noNull();
	}

	/**
	 * Map each element to pair and convert result Canal to PairCanal.
	 * 
	 * @param mapper
	 *            {@code (D data)->(K key, V value)}
	 * @return
	 */
	public <K, V> PairCanal<K, V> mapToPair(Mapper<? super D, Tuple2<K, V>> mapper)
	{
		return this.map(mapper).toPair();
	}

	/**
	 * Map each element with state.
	 * 
	 * @param stater
	 *            state producer which generates a initial state.
	 * @param mapper
	 *            {@code (D data, S state)->V value}
	 * @return
	 */
	public <S, V> Canal<V> mapWithState(Producer<S> stater, StatefulMapper<? super D, S, V> mapper)
	{
		return this.follow(new MapWithStateOp<D, S, V>(stater, mapper));
	}

	@SuppressWarnings("unchecked")
	protected Pond<?, D> newPond()
	{
		if (this.getOperator() instanceof Sourcer<?>)
		{
			return (Pond<?, D>) ((Sourcer<D>) this.getOperator()).newPond();
		}
		else
		{
			return this.getOperator().newPond();
		}
	}

	/**
	 * Pass all the elements that non-null to downstream.
	 * 
	 * @return
	 */
	@SuppressWarnings("unchecked")
	public Canal<D> noNull()
	{
		return this.filter((Filter<D>) NOT_NULL);
	}

	/**
	 * Peek the elements in this Canal, take some action and pass them to the
	 * downstream.
	 * 
	 * @param action
	 *            {@code (D data)->void} the action to be applied to each
	 *            element.
	 * @return
	 */
	public Canal<D> peek(Action<? super D> action)
	{
		return this.follow(new PeekOp<D>(action));
	}

	public <R> Canal<R> pivot(final Mapper<Object[], R> resultIniter, final PivotResultSetter<R> setter,
			Mapper<D, ?>[] restKeyers, final Mapper<D, ?> forItem, final Collection<Object> inList,
			final Aggregator<?, ?>... aggrs)
	{
		@SuppressWarnings("unchecked")
		final Mapper<D, ?>[] restKeys = restKeyers != null ? restKeyers : new Mapper[0];
		final int rests = restKeys.length;
		return this.filter(new Filter<D>()
		{
			@Override
			public boolean filter(D el) throws Exception
			{
				return inList.contains(forItem.map(el));
			}
		}).keyBy(new Mapper<D, ArrayRow>()
		{
			@Override
			public ArrayRow map(D row) throws Exception
			{
				List<Object> keys = new ArrayList<Object>();
				for (Mapper<D, ?> k : restKeys)
				{
					keys.add(k.map(row));
				}
				keys.add(forItem.map(row));
				return new ArrayRow(keys.toArray());
			}
		}).groupByKey().mapValues(new StatefulMapper<Canal<D>, ArrayRow, Tuple2<Object, List<Object>>>()
		{
			@SuppressWarnings("unchecked")
			@Override
			public Tuple2<Object, List<Object>> map(Canal<D> grp, ArrayRow key) throws Exception
			{
				D[] rows = (D[]) grp.collect().toArray();
				List<Object> res = new ArrayList<Object>(aggrs.length);
				for (Aggregator<?, ?> aggr : aggrs)
				{
					Aggregator<D, ?> agg = (Aggregator<D, ?>) aggr;
					Object value = agg.initial();
					value = agg.gather(value, rows, 0, rows.length);
					value = agg.update(value, rows, 0, rows.length);
					res.add(agg.express(0, value, rows, 0, rows.length));
				}
				return Tuple.of(key.row[key.row.length - 1], res);
			}
		}).mapKey(new Mapper<ArrayRow, ArrayRow>()
		{
			@Override
			public ArrayRow map(ArrayRow key) throws Exception
			{
				return new ArrayRow(Arrays.copyOf(key.row, key.row.length - 1));
			}
		}).groupByKey().mapValues(new Mapper<Canal<Tuple2<Object, List<Object>>>, Map<String, List<Object>>>()
		{
			@Override
			public Map<String, List<Object>> map(Canal<Tuple2<Object, List<Object>>> grp) throws Exception
			{
				return grp.<Object, List<Object>> toPair().mapKey(new Mapper<Object, String>()
				{
					@Override
					public String map(Object k) throws Exception
					{
						return k != null ? k.toString() : null;
					}
				}).collectAsMap();
			}
		}).map(new Mapper<Tuple2<ArrayRow, Map<String, List<Object>>>, R>()
		{
			@Override
			public R map(Tuple2<ArrayRow, Map<String, List<Object>>> row) throws Exception
			{
				R res = resultIniter.map(row._1.row);
				int inIdx = 0;
				for (Object inItem : inList)
				{
					List<Object> pvt = row._2.get(inItem != null ? inItem.toString() : null);
					for (int aggIdx = 0; aggIdx < aggrs.length; aggIdx++)
					{
						setter.set(res, rests, inIdx, inItem, aggIdx, aggrs, pvt != null ? pvt.get(aggIdx) : null);
					}
					inIdx++;
				}
				return res;
			}
		});
	}

	/**
	 * Reduce each element.
	 * 
	 * @param reducer
	 *            {@code (D a,D b)->D res}
	 * @return The reduce result or {@link Canal.None} only if this Canal is
	 *         empty.
	 */
	public Option<D> reduce(Reducer<D, D> reducer)
	{
		return this.reduce(reducer, null);
	}

	/**
	 * Reduce each element until the condition satisfied.
	 * 
	 * @param reducer
	 *            {@code (D a,D b)->D res}
	 * @param condition
	 * @return Some(res) if and only if the condition satisfied or None will be
	 *         returned.
	 */
	public Option<D> reduce(Reducer<D, D> reducer, Filter<D> condition)
	{
		return this.follow(new ReduceOp<D>(reducer, condition)).evaluate();
	}

	/**
	 * Reverse the elements' order in this Canal.
	 * 
	 * @return
	 */
	public Canal<D> reverse()
	{
		return this.follow(new ReverseOp<D>());
	}

	/**
	 * Right join with another Canal.
	 * 
	 * @param that
	 *            the data on right side.
	 * @param kol
	 *            {@code (D data)->K key} the kop of left.
	 * @param kor
	 *            {@code (R data)->K key} the kop of right.
	 * @return
	 */
	protected <R, K, M, N> Canal<Tuple2<K, Tuple2<Option<M>, N>>> rightJoin(Canal<R> that, Mapper<D, K> kol,
			Mapper<R, K> kor)
	{
		return rightJoin(that, kol, kor, new DefaultVop<D, M>(), new DefaultVop<R, N>());
	}

	/**
	 * Right join with another Canal.
	 * 
	 * @param that
	 *            the data on right side.
	 * @param kol
	 *            {@code (D data)->K key} the kop of left.
	 * @param kor
	 *            {@code (R data)->K key} the kop of right.
	 * @param vol
	 *            {@code (D data)->M value} the vop of left.
	 * @param vor
	 *            {@code (R data)->N value} the vop of right.
	 * @return
	 */
	public <R, K, M, N> Canal<Tuple2<K, Tuple2<Option<M>, N>>> rightJoin(Canal<R> that, Mapper<D, K> kol,
			Mapper<R, K> kor, Mapper<D, M> vol, Mapper<R, N> vor)
	{
		return this.follow(new RightJoinOp<D, R, K, M, N>(that, kol, kor, vol, vor));
	}

	protected Canal<D> setOperator(Operator<?, D> operator)
	{
		this.operator = operator;
		return this;
	}

	protected Canal<D> setUpstream(Canal<?> upstream)
	{
		this.upstream = upstream;
		return this;
	}

	/**
	 * Skip at most {@code skip} elements and pass the rests to downstream.
	 * 
	 * @param offset
	 * @return
	 */
	public Canal<D> skip(int offset)
	{
		return this.follow(new SkipOp<D>(offset));
	}

	/**
	 * Make window to hold data from upstream, pass each window to downstream
	 * and slide the window as the size of window.
	 * 
	 * @param size
	 *            The max size of the window to hold data.
	 * @return
	 */
	public Canal<Iterable<D>> sliding(int size)
	{
		return this.sliding(size, size);
	}

	/**
	 * Make window to hold data from upstream, pass each window to downstream
	 * and slide the window by step.
	 * 
	 * @param size
	 *            The max size of the window to hold data.
	 * @param step
	 *            Sliding step length.
	 * @return
	 */
	public Canal<Iterable<D>> sliding(int size, int step)
	{
		return this.follow(new SlidingOp<D>(size, step));
	}

	/**
	 * Sort each element in this Canal by given Comparable extractor.
	 * 
	 * @param cmp
	 *            The Comparable extractor.
	 * @return
	 */
	@SuppressWarnings({ "rawtypes", "unchecked" })
	public Canal<D> sortBy(Mapper<? super D, Comparable> cmp)
	{
		return this.follow(new SortByOp<D>(Tools.listOfArray(new ArrayList<Comparator<? super D>>(), comparator(cmp))));
	}

	/**
	 * Sort each element in this Canal by given Comparable extractors.
	 * 
	 * @param cmps
	 *            The Comparable extractors.
	 * @return
	 */
	@SuppressWarnings("rawtypes")
	public Canal<D> sortBy(Mapper<? super D, Comparable>... cmps)
	{
		List<Comparator<? super D>> cmp = (List<Comparator<? super D>>) Canal.of(cmps)
				.map(new Mapper<Mapper<? super D, Comparable>, Comparator<? super D>>()
				{
					@Override
					public Comparator<? super D> map(Mapper<? super D, Comparable> el) throws Exception
					{
						return comparator(el);
					}
				}).collect();
		return this.follow(new SortByOp<D>(cmp));
	}

	/**
	 * Sort each element in this Canal by given orders.
	 * 
	 * @param orders
	 *            Either Mapper or Boolean.<br />
	 *            The Mapper type parameter stands for a vop to extract value to
	 *            be compared from a given element.<br />
	 *            The Boolean type parameter means the ascending order of its
	 *            previous Mapper parameter.
	 * @return
	 */
	public Canal<D> sortBy(Object... orders)
	{
		return this.follow(new SortByOp<D>(Canal.<D> comparatorsOfOrders(orders)));
	}

	/**
	 * Sort each element in this Canal by natural ascending order.
	 * 
	 * @return
	 */
	public Canal<D> sortWith()
	{
		return sortWith(null);
	}

	/**
	 * Sort each element in this Canal by natural order.
	 * 
	 * @param ascend
	 * @return
	 */
	public Canal<D> sortWith(boolean ascend)
	{
		return sortWith(null, ascend);
	}

	/**
	 * Sort each element in this Canal by a given Comparator in ascending order.
	 * 
	 * @param cmp
	 * @return
	 */
	public Canal<D> sortWith(Comparator<? super D> cmp)
	{
		return sortWith(cmp, true);
	}

	/**
	 * Sort each element in this Canal by a given Comparator.
	 * 
	 * @param cmp
	 * @param ascend
	 * @return
	 */
	public Canal<D> sortWith(Comparator<? super D> cmp, boolean ascend)
	{
		if (cmp == null && !ascend)
		{
			return this.follow(new SortWithOp<D>(new DefaultComparator<D>(), ascend));
		}
		else
		{
			return this.follow(new SortWithOp<D>(cmp, ascend));
		}
	}

	/**
	 * Stratify each element in this Canal by given Comparable extractor.
	 * 
	 * @param cmp
	 *            The Comparable extractor.
	 * @return
	 */
	@SuppressWarnings({ "rawtypes" })
	public Canal<Canal<D>> stratifyBy(Mapper<? super D, Comparable> cmp)
	{
		return this.stratifyWith(comparator(cmp));
	}

	/**
	 * Stratify each element in this Canal by given Comparable extractors.
	 * 
	 * @param cmps
	 *            The Comparable extractors.
	 * @return
	 */
	@SuppressWarnings("rawtypes")
	public Canal<Canal<D>> stratifyBy(Mapper<? super D, Comparable>... cmps)
	{
		List<Comparator<? super D>> cmp = (List<Comparator<? super D>>) Canal.of(cmps)
				.map(new Mapper<Mapper<? super D, Comparable>, Comparator<? super D>>()
				{
					@Override
					public Comparator<? super D> map(Mapper<? super D, Comparable> el) throws Exception
					{
						return comparator(el);
					}
				}).collect();
		return this.stratifyWith(comparator(cmp));
	}

	/**
	 * Stratify each elements into levels according to the given orders.
	 * 
	 * @param orders
	 *            Either Mapper or Boolean.<br />
	 *            The Mapper type parameter stands for a vop to extract value to
	 *            be compared from a given element.<br />
	 *            The Boolean type parameter means the ascending order of its
	 *            previous Mapper parameter.
	 * @return
	 */
	public Canal<Canal<D>> stratifyBy(Object... orders)
	{
		return this.stratifyWith(comparator(Canal.<D> comparatorsOfOrders(orders)));
	}

	/**
	 * Stratify each elements into levels according to the given Comparator.
	 * 
	 * @param cmp
	 * @return
	 */
	public Canal<Canal<D>> stratifyWith(Comparator<? super D> cmp)
	{
		return this.follow(new StratifyWithOp<D>(cmp));
	}

	/**
	 * Stratify each elements into levels according to the given Comparator and
	 * order.
	 * 
	 * @param cmp
	 * @param ascend
	 * @return
	 */
	@SuppressWarnings("unchecked")
	public Canal<Canal<D>> stratifyWith(Comparator<? super D> cmp, boolean ascend)
	{
		return this.stratifyWith((Comparator<? super D>) (ascend ? cmp : inverse(cmp)));
	}

	/**
	 * Pass the elements in this Canal but not in that Canal to the downstream.
	 * 
	 * @param that
	 * @return
	 */
	public Canal<D> subtract(Canal<? extends D> that)
	{
		return subtract(that, (HashedEquality<? super D>) null);
	}

	/**
	 * Pass the elements in this Canal but not in that Canal to the downstream.
	 * 
	 * @param that
	 * @param eql
	 * @return
	 */
	public Canal<D> subtract(Canal<? extends D> that, HashedEquality<? super D> eql)
	{
		return this.follow(new SubtractOp<D>(that, eql));
	}

	/**
	 * Pass the elements in this Canal but not in that Canal to the downstream.
	 * 
	 * @param that
	 * @param xtr
	 * @return
	 */
	public Canal<D> subtract(Canal<? extends D> that, Mapper<? super D, ?> xtr)
	{
		return this.subtract(that, PartialHashedEquality.of(xtr));
	}

	/**
	 * Take first few elements within a given limit number.
	 * 
	 * @param limit
	 * @return
	 */
	public Collection<D> take(int limit)
	{
		return this.take(limit, null);
	}

	/**
	 * Take first few elements within a given limit number into a given result
	 * Collection.
	 * 
	 * @param limit
	 * @param result
	 * @return
	 */
	public Collection<D> take(int limit, Collection<D> result)
	{
		return this.follow(new TakeOp<D>(limit, result)).evaluate();
	}

	@SuppressWarnings("unchecked")
	public ArrayCanal toArrays()
	{
		return (ArrayCanal) new ArrayCanal().setUpstream((Canal<?>) this.getUpstream())
				.setOperator((Operator<Object[], Object[]>) this.getOperator());
	}

	/**
	 * Convert this Canal to PairCanal.<br />
	 * The elements' type in this Canal MUST be {@code Tuple2<K,V>}.
	 * 
	 * @return
	 */
	@SuppressWarnings("unchecked")
	public <K, V> PairCanal<K, V> toPair()
	{
		return (PairCanal<K, V>) new PairCanal<K, V>().setUpstream(this.getUpstream())
				.setOperator((Operator<?, Tuple2<K, V>>) this.getOperator());
	}

	/**
	 * Convert this Canal to RowCanal.<br />
	 * Only the elements' type of {@code Map<String,Object>} will be taken into
	 * the downstream.
	 * 
	 * @return
	 */
	@SuppressWarnings("unchecked")
	public <R extends Map<String, Object>> RowCanal<R> toRows()
	{
		return (RowCanal<R>) new RowCanal<R>().setUpstream((Canal<R>) this.getUpstream())
				.setOperator((Operator<R, R>) this.getOperator());
	}

	/**
	 * To concatenate elements in this Canal to a String using comma as
	 * delimiter and wrapped by brackets.
	 */
	@Override
	public String toString()
	{
		return toString(",", "[", "]");
	}

	/**
	 * To concatenate elements in this Canal to a String with given delimiter.
	 * 
	 * @param delimiter
	 * @return
	 */
	public String toString(CharSequence delimiter)
	{
		return toString(delimiter, null, null);
	}

	/**
	 * To concatenate elements in this Canal to a String with given delimiter,
	 * wrapped by given prefix and suffix.
	 * 
	 * @param delimiter
	 * @param prefix
	 * @param suffix
	 * @return
	 */
	public String toString(CharSequence delimiter, CharSequence prefix, CharSequence suffix)
	{
		return toString(delimiter, prefix, suffix, true);
	}

	/**
	 * To concatenate elements in this Canal to a String with given delimiter,
	 * wrapped by given prefix and suffix. When the Canal is empty and the
	 * emptyWrap is false then the prefix and suffix will not be wrapped.
	 * 
	 * @param delimiter
	 * @param prefix
	 * @param suffix
	 * @param emptyWrap
	 * @return
	 */
	public String toString(CharSequence delimiter, CharSequence prefix, CharSequence suffix, boolean emptyWrap)
	{
		return this.follow(new StringConcater<D>(delimiter, prefix, suffix, emptyWrap)).evaluate();
	}

	public Canal<D> uncache()
	{
		if (this.getOperator() instanceof CacheOp)
		{
			((CacheOp<?>) this.getOperator()).cache.clear();
			return this.getUpstream();
		}
		else
		{
			return this;
		}
	}

	/**
	 * Union with another given Canal.
	 * 
	 * @param that
	 * @return
	 */
	public Canal<D> union(Canal<? extends D> that)
	{
		return this.follow(new UnionOp<D>(this, that));
	}

	/**
	 * Pass the elements to downstream until some one satisfied the until
	 * condition.
	 * 
	 * @param until
	 * @return
	 */
	public Canal<D> until(Filter<D> until)
	{
		return this.follow(new UntilOp<D>(until, null));
	}

	/**
	 * Pass the elements to downstream until some one satisfied the until
	 * condition. The satisfied element will be put into the drop array if the
	 * array not null or not empty. If no satisfied element then Option.none()
	 * will be put into the drop array.
	 * 
	 * @param until
	 * @param drop
	 * @return
	 */
	public Canal<D> until(Filter<D> until, Option<D>[] drop)
	{
		return this.follow(new UntilOp<D>(until, drop));
	}

	@SuppressWarnings("unchecked")
	public <V> Canal<V> window(final StatefulMapper<D, Aggregator<V, ?>[], V> rower,
			final WindowFunctionResultSetter<V> setter, final Aggregator<?, ?>... aggrs)
	{
		Canal<V> canal = this.map(new Mapper<D, V>()
		{
			@Override
			public V map(D el) throws Exception
			{
				return rower.map(el, (Aggregator<V, ?>[]) aggrs);
			}
		});

		int idx = 0;
		for (final Aggregator<?, ?> aggr : aggrs)
		{
			final Aggregator<V, ?> agg = (Aggregator<V, ?>) aggr;
			final int idn = idx++;
			final WindowRanger<V> ranger = getWindowRanger(agg);

			canal = canal.stratifyBy((Object[]) agg.partBy()).flatMap(new Mapper<Canal<V>, Iterable<V>>()
			{
				@Override
				public Iterable<V> map(Canal<V> partition) throws Exception
				{
					List<List<V>> ordered = (List<List<V>>) partition.stratifyBy((Object[]) agg.orderBy())
							.map(new Mapper<Canal<V>, List<V>>()
							{
								@Override
								public List<V> map(Canal<V> el) throws Exception
								{
									return (List<V>) el.collect(new ArrayList<V>());
								}
							}).collect(new ArrayList<List<V>>());

					Collection<V> part = Canal.of(ordered).flatMap(new Mapper<List<V>, Iterable<V>>()
					{
						@Override
						public Iterable<V> map(List<V> el) throws Exception
						{
							return el;
						}
					}).collect(new ArrayList<V>());

					V[] rows = (V[]) part.toArray(new Object[0]);

					int from = 0, to = 0, levelFrom = 0, levelTo = 0, i = 0;
					int[] range = new int[] { 0, 0 };
					Object gather = agg.initial(), update = null;

					for (List<V> level : ordered)
					{
						levelFrom = levelTo;
						levelTo += level.size();

						from = to;

						while (from < levelTo)
						{
							to = ranger.step(rows, from, levelFrom, levelTo);

							// Find range only once in each step
							ranger.range(range, rows, from, levelFrom, levelTo);

							gather = agg.gather(gather, rows, levelFrom, levelTo);

							update = agg.update(gather, rows, range[0], range[1]);

							for (i = from; i < to && i < levelTo; i++)
							{
								setter.set(rows[i], idn, agg, (Object) (range[0] >= range[1] ? null
										: agg.express(i, update, rows, range[0], range[1])));
							}

							from = to;
						}
					}

					return part;
				}
			});
		}

		return canal;
	}

	/**
	 * Zip each element with element in another Canal into a {@code Tuple2<D,E>}
	 * .
	 * 
	 * @param that
	 * @return
	 */
	public <E> PairCanal<D, E> zip(Canal<E> that)
	{
		return this.follow(new ZipOp<D, E>(that)).toPair();
	}

	/**
	 * Zip each element with element in another Canal into a
	 * {@code Tuple2<Option<D>,Option<E>>}. Value {@code None} would be filled
	 * in case that the element was missing on the corresponding position.
	 * 
	 * @param that
	 * @return
	 */
	public <E> PairCanal<Option<D>, Option<E>> zipOuter(Canal<E> that)
	{
		return this.follow(new ZipOuterOp<D, E>(that)).toPair();
	}

	/**
	 * Zip each element in this Canal with its index number as a {@code Tuple2
	 * <D,Integer>}.
	 * 
	 * @return
	 */
	public PairCanal<D, Integer> zipWithIndex()
	{
		return this.follow(new ZipWithIndexOp<D>()).toPair();
	}

	/**
	 * Zip each element in this Canal with its index number as a {@code Tuple2
	 * <D,Long>}.
	 * 
	 * @return
	 */
	public PairCanal<D, Long> zipWithIndexLong()
	{
		return this.follow(new ZipWithIndexLongOp<D>()).toPair();
	}

	/**
	 * Zip each element in this Canal with a flag indicates its phase:<br/>
	 * <ul>
	 * <li>1 (0b01): head</li>
	 * <li>2 (0b10): tail</li>
	 * <li>3 (0b11): both</li>
	 * <li>0 (0b00): body</li>
	 * </ul>
	 * 
	 * @return
	 */
	public PairCanal<D, Integer> zipWithPhase()
	{
		return this.follow(new ZipWithPhaseOp<D>()).toPair();
	}
}
