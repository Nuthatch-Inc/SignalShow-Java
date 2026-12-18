package signals.core;

import java.awt.image.renderable.ParameterBlock;
import java.io.IOException;
import java.util.*;
import signals.functionterm.*;
import signals.operation.*;

import static signals.core.ProjectStream.require;

/** Restores only built-in menu items and the internal terms used by complex editors. */
final class ProjectGenerators {
    // A different generator key prevents an older reader from silently
    // changing the seeded sample sequence. The parameter schema is unchanged.
    private static final String BINOMIAL_CDF = "BinomialNoiseFunctionTerm1D.cdf";
    private static final int MAX_GENERATORS = 4096;
    private final ProjectStream io;
    private static final Map<String, Class<? extends DataGenerator>> catalog = new HashMap<>();
    private static final Set<Class<? extends DataGenerator>> one = new HashSet<>();
    private static final Set<Class<? extends DataGenerator>> two = new HashSet<>();
    private final IdentityHashMap<DataGenerator, Integer> ids = new IdentityHashMap<>();
    private final List<DataGenerator> restored = new ArrayList<>();

    ProjectGenerators(ProjectStream io) {
        this.io = io;
    }

    static {
        var menu = new DataGeneratorCollections();
        catalog.put(BINOMIAL_CDF, BinomialNoiseFunctionTerm1D.class);
        one.addAll(menu.getFunctionTerm1DList());
        one.add(SineChirpFunctionTerm1D.class);
        one.addAll(menu.getUnary1DList());
        one.addAll(menu.getBinary1DList());
        two.addAll(menu.getAnalytic2DList());
        two.addAll(menu.getImage2DList());
        two.addAll(menu.getNoise2DList());
        two.addAll(List.of(XYFunctionTerm2D.class, PolarFunctionTerm2D.class));
        two.addAll(menu.getUnary2DList());
        two.addAll(menu.getBinary2DList());
        for (var types : List.of(one, two)) {
            for (var type : types) catalog.put(type.getSimpleName(), type);
        }
    }

    <T extends DataGenerator> T item(T source, Class<T> expected, boolean image) throws IOException {
        Integer id = ids.get(source);
        int index = io.count(id == null ? restored.size() : id, restored.size());
        if (index < restored.size()) {
            DataGenerator previous = restored.get(index);
            require(expected.isInstance(previous) && (image ? two : one).contains(previous.getClass()),
                    "Invalid reference to a project term.");
            return expected.cast(previous);
        }
        require(index < MAX_GENERATORS, "Too many terms or operations in this project.");
        String key = io.text(io.reading() ? "" :
                source instanceof BinomialNoiseFunctionTerm1D binomial && binomial.usesInverseCdf()
                        ? BINOMIAL_CDF : source.getClass().getSimpleName());
        Class<? extends DataGenerator> type = catalog.get(key);
        require(type != null && expected.isAssignableFrom(type) && (image ? two : one).contains(type)
                && (io.reading() || type == source.getClass()), "Unrecognized term or operation.");
        restored.add(null); // Children can only refer to completed definitions.
        if (!io.reading()) ids.put(source, index);
        DataGenerator result;
        if (SeparableFunctionTerm2D.class.isAssignableFrom(type)) {
            var xy = (SeparableFunctionTerm2D) source;
            ParameterBlock block = new ParameterBlock();
            block.addSource(item(xy == null ? null : xy.getFunctionTerm1DA(), FunctionTerm1D.class, false));
            block.addSource(item(xy == null ? null : xy.getFunctionTerm1DB(), FunctionTerm1D.class, false));
            result = io.reading() ? ProjectIO.model(() -> instantiate(type, block)) : source;
        } else {
            result = io.reading() ? ProjectIO.model(() -> instantiate(type, null).getDefaultInstance()) : source;
            if (result instanceof Operation op) {
                settings(op);
            } else {
                parameters(result);
                if (io.reading() && result instanceof BinomialNoiseFunctionTerm1D binomial
                        && !BINOMIAL_CDF.equals(key) && binomial.usesInverseCdf()) {
                    binomial.useLegacySequence();
                }
            }
        }
        restored.set(index, result);
        return expected.cast(result);
    }

    private static DataGenerator instantiate(Class<? extends DataGenerator> type, ParameterBlock block)
            throws IOException {
        try {
            return type.getConstructor(ParameterBlock.class).newInstance(block);
        } catch (ReflectiveOperationException e) {
            throw new IOException("Could not restore the selected term.", e);
        }
    }

    private void parameters(DataGenerator term) throws IOException {
        // The defaults supply the schema and bundled resources. Never open a resource
        // named in a file. A noise wrapper delegates these values to its live 1D term.
        ParameterBlock block = term.getParamBlock();
        int n = io.count(block.getNumParameters(), 32);
        require(n == block.getNumParameters(), "The term's parameter list has changed.");
        for (int i = 0; i < n; i++) {
            Object current = block.getObjectParameter(i);
            if (current instanceof Integer value) {
                int v = io.number(value);
                if (io.reading()) block.set(v, i);
            } else if (current instanceof Double value) {
                double v = io.scalar(value);
                require(Double.isFinite(v), "A term has an invalid parameter.");
                if (io.reading()) block.set(v, i);
            } else {
                throw new IOException("Unsupported term parameter.");
            }
        }
        // Project fields go directly into ParameterBlock, bypassing editor setters.
        if (term instanceof BesselFunctionTerm1D bessel) {
            require(bessel.hasValidOrder() && bessel.getWidth() != 0,
                    "Bessel requires a nonzero width and a whole order from 0 to 100000.");
        }
        if (term instanceof CosineFunctionTerm1D wave) {
            require(wave.getWidth() != 0, "A sinusoid requires a nonzero period.");
        }
        if (term instanceof SquareWaveFunctionTerm1D square) {
            require(square.getWidth() != 0, "Square Wave requires a nonzero period.");
        }
        if (term instanceof HanningWindowFunctionTerm1D hann) {
            require(hann.getWidth() != 0, "Hann requires a nonzero half-width.");
        }
        DataGenerator parameters = term instanceof NoiseFunctionTerm2D noise ? noise.getFunctionTerm1D() : term;
        // Apply the same positive mean to legacy signed Rayleigh settings in either dimension.
        if (io.reading() && parameters instanceof RayleighNoiseFunctionTerm1D rayleigh)
            rayleigh.setCenter(block.getDoubleParameter(rayleigh.getCenterIndex()));
        if (parameters instanceof PoissonNoiseFunctionTerm1D poisson) {
            require(poisson.hasValidMean(), "Poisson Noise needs a mean from 0 to 100000.");
        }
        if (term instanceof BinomialNoiseFunctionTerm1D binomial) {
            require(binomial.hasValidParameters(),
                    "Binomial Noise needs 1 to 100000 trials and a mean between zero and the trial count.");
        }
        if (io.hasExtendedOptions() && term instanceof PoissonProcessFunctionTerm1D process) {
            String sampling = io.text(process.getSampling().name());
            if (io.reading()) process.setSampling(PoissonProcessFunctionTerm1D.Sampling.valueOf(sampling));
        }
        if (io.hasGridOptions() && term instanceof RectApertureFunctionTerm2D rectangle) {
            boolean weighted = io.flag(rectangle.isWeightedEdges());
            if (io.reading()) rectangle.setWeightedEdges(weighted);
        }
        if (term instanceof DataFunctionTerm1D data) {
            int mode = io.count(data.getMode(), io.hasGridOptions()
                    ? Constants.SCALE_BY_FACTOR_MODE : Constants.SCALE_AND_PAD_MODE);
            require(mode == Constants.CROP_MODE || mode == Constants.SCALE_AND_PAD_MODE
                    || mode == Constants.SCALE_BY_FACTOR_MODE, "Unsupported sampled profile mode.");
            if (io.hasGridOptions()) {
                double scale = io.scalar(data.getScaleFactor());
                require(Double.isFinite(scale) && scale > 0, "Sample spacing must be positive.");
                if (io.reading()) data.setScaleFactor(scale);
            }
            String label = data.getDescriptor();
            if (io.flag(label != null)) {
                String value = io.text(label);
                if (io.reading()) data.setDescriptor(value);
            }
            double[] values = io.samples(io.reading() ? null : (double[]) block.getSource(0));
            if (io.reading()) {
                data.setMode(mode);
                block.addSource(values);
            }
        }
        if (term instanceof ImageFunctionTerm2D picture) {
            int mode = io.count(picture.getMode(), Constants.SCALE_AND_PAD_MODE);
            if (io.reading()) picture.setMode(mode);
        }
        if (term instanceof DataFunctionTerm2D data) {
            int cols = io.count(io.reading() ? 0 : data.getXDimension(), ProjectStream.MAX_SAMPLES);
            int rows = io.count(io.reading() ? 0 : data.getYDimension(), ProjectStream.MAX_SAMPLES);
            double[] values = io.samples(io.reading() ? null : data.getOriginalData());
            require((long) cols * rows == values.length, "The image shape does not match its samples.");
            if (io.reading()) block.addSource(values).addSource(cols).addSource(rows);
        }
    }

    private void settings(Operation op) throws IOException {
        // Operation options live in the controls' model interfaces, outside ParameterBlock.
        if (op instanceof ParametricOperation params) {
            int n = io.count(params.getNumParams(), 32);
            require(n == params.getNumParams(), "The operation's options have changed.");
            for (int i = 0; i < n; i++) {
                double value = io.scalar(params.getValue(i));
                require(Double.isFinite(value), "A calculation has an invalid option.");
                if (io.reading()) {
                    params.setValue(i, value);
                    require(params.getValue(i) == value, "An operation option cannot be restored exactly.");
                }
            }
        }
        if (op instanceof BooleanOperation option && (io.hasExtendedOptions() || !(op instanceof DivideOp))) {
            boolean value = io.flag(option.isSelected());
            if (io.reading()) option.setSelected(value);
        }
        if (io.hasGridOptions() && op instanceof BinaryOperation binary) {
            boolean align = io.flag(binary.isAlignCoordinates());
            if (io.reading()) binary.setAlignCoordinates(align);
        }
        if (op instanceof CepstrumOp cepstrum) {
            if (io.hasExtendedOptions()) {
                String mode = io.text(cepstrum.getMode().name());
                if (io.reading()) cepstrum.setMode(CepstrumOp.Mode.valueOf(mode));
            } else {
                cepstrum.setMode(CepstrumOp.Mode.LEGACY);
            }
        }
        if (op instanceof Directional2DOperation direction) {
            boolean value = io.flag(direction.isXDirection());
            if (io.reading()) direction.setXDirection(value);
        }
        if (op instanceof NormalizationOperation normalization) {
            int value = io.count(normalization.getNormalization(), Transforms.NORMALIZE_NONE);
            if (io.reading()) normalization.setNormalization(value);
        }
        if (op instanceof InterpolationUser interpolation) {
            int value = io.count(interpolation.getInterpolation(), 3);
            if (io.reading()) interpolation.setInterpolation(value);
        }
        if (io.hasGridOptions() && op instanceof RotateOp2D rotation) {
            boolean counterclockwise = io.flag(rotation.isCounterclockwise());
            boolean samplePivot = io.flag(rotation.isSamplePivot());
            if (io.reading()) {
                rotation.setCounterclockwise(counterclockwise);
                rotation.setSamplePivot(samplePivot);
            }
        }
        if (op instanceof HologramEncoderOp hologram) {
            boolean random = io.flag(hologram.isRandomPhase());
            boolean diffuse = io.flag(hologram.isErrorDiffusion());
            boolean wide = io.flag(hologram.isWiderApertures());
            if (io.reading()) {
                hologram.setRandomPhase(random);
                hologram.setErrorDiffusion(diffuse);
                hologram.setWiderApertures(wide);
            }
        }
        if (op instanceof PhaseDetourHologramOp hologram) {
            boolean random = io.flag(hologram.isRandomPhase());
            boolean diffuse = io.flag(hologram.isErrorDiffusion());
            boolean wide = io.flag(hologram.isWiderApertures());
            if (io.reading()) {
                hologram.setRandomPhase(random);
                hologram.setErrorDiffusion(diffuse);
                hologram.setWiderApertures(wide);
            }
            if (io.hasExtendedOptions()) {
                int seed = io.count(hologram.getPhaseSeed(), PhaseDetourHologramOp.MAX_PHASE_SEED);
                if (io.reading()) hologram.setPhaseSeed(seed);
            }
        }
    }
}
